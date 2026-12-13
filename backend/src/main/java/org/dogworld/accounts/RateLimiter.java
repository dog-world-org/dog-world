package org.dogworld.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Counts attempts in memory, per key such as "signin-ip:203.0.113.7".
 * Enough for one server; the counts are lost on restart.
 */
@Component
class RateLimiter {

    private static final int CLEAN_UP_SIZE = 10_000;

    private record Window(int count, Instant endsAt) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    private final Clock clock;

    RateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Counts one attempt and throws "429 Too Many Requests" when there have been more than the limit. */
    void check(String key, int limit, Duration length) {
        Instant now = clock.instant();
        if (windows.size() > CLEAN_UP_SIZE) {
            windows.values().removeIf(window -> window.endsAt().isBefore(now));
        }
        Window window = windows.compute(key, (k, old) -> old == null || old.endsAt().isBefore(now)
                ? new Window(1, now.plus(length))
                : new Window(old.count() + 1, old.endsAt()));
        if (window.count() > limit) {
            throw ApiError.tooManyRequests(Duration.between(now, window.endsAt()));
        }
    }

    void reset(String key) {
        windows.remove(key);
    }

    void clear() {
        windows.clear();
    }
}
