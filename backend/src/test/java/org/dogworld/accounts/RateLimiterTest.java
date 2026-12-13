package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private static final Duration MINUTE = Duration.ofMinutes(1);

    private final Clock clock = mock();
    private final RateLimiter limiter = new RateLimiter(clock);

    @BeforeEach
    void startAtAFixedTime() {
        when(clock.instant()).thenReturn(TestData.NOW);
    }

    @Test
    void attemptOverTheLimitGets429AndSaysWhenToRetry() {
        limiter.check("a", 2, MINUTE);
        limiter.check("a", 2, MINUTE);

        assertThatThrownBy(() -> limiter.check("a", 2, MINUTE))
                .isInstanceOfSatisfying(ApiError.class, error -> {
                    assertThat(error.getStatusCode().value()).isEqualTo(429);
                    assertThat(error.getHeaders().getFirst("Retry-After")).isEqualTo("60");
                });
    }

    @Test
    void eachKeyIsCountedOnItsOwn() {
        limiter.check("a", 1, MINUTE);

        assertThatCode(() -> limiter.check("b", 1, MINUTE)).doesNotThrowAnyException();
    }

    @Test
    void countStartsAgainOnceTheWindowHasEnded() {
        limiter.check("a", 1, MINUTE);
        when(clock.instant()).thenReturn(TestData.NOW.plusSeconds(61));

        assertThatCode(() -> limiter.check("a", 1, MINUTE)).doesNotThrowAnyException();
    }
}
