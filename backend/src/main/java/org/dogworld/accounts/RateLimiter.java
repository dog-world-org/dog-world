package org.dogworld.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.convert.DurationStyle;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Counts attempts in memory and refuses when there are too many. Enough for one server; the counts are lost
 * on restart. Each limit can be changed with the setting dogworld.rate-limit.NAME, written as
 * "attempts/time", for example "10/1m".
 */
@Component
public class RateLimiter {

    enum Limit {
        SIGNUP_IP("signup-ip", "10/1m"),
        SIGNUP_EMAIL("signup-email", "3/15m"),
        SIGNIN_IP("signin-ip", "10/1m"),
        REFRESH_IP("refresh-ip", "60/1m"),
        VERIFY_IP("verify-ip", "10/1m"),
        RESET_REQUEST_IP("reset-request-ip", "10/1m"),
        RESET_REQUEST_EMAIL("reset-request-email", "3/15m"),
        RESET_IP("reset-ip", "10/1m"),
        PASSWORD_USER("password-user", "5/15m"),
        RESEND_USER("resend-user", "3/15m"),
        SUGGESTION_USER("suggestion-user", "10/1h"),
        SEARCH_IP("search-ip", "60/1m"),
        DELETE_ACCOUNT_USER("password-user", "5/15m");

        private final String setting;
        private final String standard;

        Limit(String setting, String standard) {
            this.setting = setting;
            this.standard = standard;
        }
    }

    private static final int CLEAN_UP_SIZE = 10_000;

    private record Allowed(int attempts, Duration length) {
    }

    private record Window(int count, Instant endsAt) {
    }

    private final Map<Limit, Allowed> limits = new EnumMap<>(Limit.class);
    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    RateLimiter(Clock clock, Environment settings) {
        this.clock = clock;
        for (Limit limit : Limit.values()) {
            String name = "dogworld.rate-limit." + limit.setting;
            limits.put(limit, parse(name, settings.getProperty(name, limit.standard)));
        }
    }

    /** Counts one attempt by "who" and throws "429 Too Many Requests" when there have been too many. */
    void check(Limit limit, String who) {
        Allowed allowed = limits.get(limit);
        Instant now = clock.instant();
        if (windows.size() > CLEAN_UP_SIZE) {
            windows.values().removeIf(window -> window.endsAt().isBefore(now));
        }
        Window window = windows.compute(limit + " " + who, (k, old) -> old == null || old.endsAt().isBefore(now)
                ? new Window(1, now.plus(allowed.length()))
                : new Window(old.count() + 1, old.endsAt()));
        if (window.count() > allowed.attempts()) {
            throw ApiError.tooManyRequests(Duration.between(now, window.endsAt()));
        }
    }

    /** For other modules: counts one search from this address, and throws "429" when there were too many. */
    public void checkSearch(String address) {
        check(Limit.SEARCH_IP, address);
    }

    void clear() {
        windows.clear();
    }

    private static Allowed parse(String name, String value) {
        try {
            String[] parts = value.split("/");
            var allowed = new Allowed(Integer.parseInt(parts[0].strip()),
                    DurationStyle.detectAndParse(parts[1].strip()));
            if (allowed.attempts() > 0 && allowed.length().isPositive()) {
                return allowed;
            }
        } catch (RuntimeException e) {
            // Reported below, with the setting's name.
        }
        throw new IllegalStateException("The setting " + name + " must look like 10/1m, not: " + value);
    }
}
