package org.dogworld.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Slows down password guessing without letting a stranger lock someone out.
 *
 * <ul>
 * <li>For one email from one address, each wrong password after the first few doubles the wait before the
 * next try. Other addresses, including the real owner's, are not affected.</li>
 * <li>One address with many wrong passwords, whatever the email, is locked for a while.</li>
 * </ul>
 *
 * Counts are kept in memory: enough for one server, and lost on restart.
 */
@Component
@EnableConfigurationProperties(SignInProperties.class)
class SignInThrottle {

    private static final int CLEAN_UP_SIZE = 10_000;
    private static final Duration FORGET_AFTER = Duration.ofDays(1);

    private record Pair(int failures, Instant lastFailure, Instant waitUntil) {
    }

    private record Address(int failures, Instant countingUntil, Instant lockedUntil) {
    }

    private final Map<String, Pair> pairs = new ConcurrentHashMap<>();
    private final Map<String, Address> addresses = new ConcurrentHashMap<>();
    private final Clock clock;
    private final SignInProperties settings;

    SignInThrottle(Clock clock, SignInProperties settings) {
        this.clock = clock;
        this.settings = settings;
    }

    /** Throws "429 Too Many Requests" while this address, or this email from this address, has to wait. */
    void check(String email, String ip) {
        Instant now = clock.instant();
        Address address = addresses.get(ip);
        if (address != null && address.lockedUntil().isAfter(now)) {
            throw ApiError.tooManyRequests(Duration.between(now, address.lockedUntil()));
        }
        Pair pair = pairs.get(key(email, ip));
        if (pair != null && pair.waitUntil().isAfter(now)) {
            throw ApiError.tooManyRequests(Duration.between(now, pair.waitUntil()));
        }
    }

    void failed(String email, String ip) {
        Instant now = clock.instant();
        cleanUp(now);
        pairs.compute(key(email, ip), (k, old) -> {
            int failures = old == null || old.lastFailure().plus(FORGET_AFTER).isBefore(now) ? 1 : old.failures() + 1;
            return new Pair(failures, now, now.plus(delayAfter(failures)));
        });
        addresses.compute(ip, (k, old) -> {
            boolean expired = old == null || old.countingUntil().isBefore(now);
            int failures = expired ? 1 : old.failures() + 1;
            Instant countingUntil = expired ? now.plus(settings.addressLock()) : old.countingUntil();
            Instant lockedUntil = failures >= settings.addressFailures() ? now.plus(settings.addressLock()) : now;
            return new Address(failures, countingUntil, lockedUntil);
        });
    }

    /** The right password ends the delays for this pair. The address count stays. */
    void succeeded(String email, String ip) {
        pairs.remove(key(email, ip));
    }

    void clear() {
        pairs.clear();
        addresses.clear();
    }

    private Duration delayAfter(int failures) {
        int extra = failures - settings.freeAttempts();
        if (extra <= 0) {
            return Duration.ZERO;
        }
        // Shifting is capped, so the number cannot overflow.
        Duration delay = settings.firstDelay().multipliedBy(1L << Math.min(extra - 1, 30));
        return delay.compareTo(settings.longestDelay()) > 0 ? settings.longestDelay() : delay;
    }

    private void cleanUp(Instant now) {
        if (pairs.size() > CLEAN_UP_SIZE) {
            pairs.values().removeIf(pair -> pair.lastFailure().plus(FORGET_AFTER).isBefore(now));
        }
        if (addresses.size() > CLEAN_UP_SIZE) {
            addresses.values().removeIf(address -> address.countingUntil().isBefore(now)
                    && !address.lockedUntil().isAfter(now));
        }
    }

    private static String key(String email, String ip) {
        return email.strip().toLowerCase(Locale.ROOT) + " " + ip;
    }
}
