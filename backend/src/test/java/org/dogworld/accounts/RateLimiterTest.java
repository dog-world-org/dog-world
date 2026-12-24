package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.dogworld.accounts.RateLimiter.Limit.SIGNIN_IP;
import static org.dogworld.accounts.RateLimiter.Limit.SIGNUP_EMAIL;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

class RateLimiterTest {

    private final Clock clock = mock();
    private final MockEnvironment settings = new MockEnvironment()
            .withProperty("dogworld.rate-limit.signin-ip", "2/1m");
    private RateLimiter limiter;

    @BeforeEach
    void startAtAFixedTime() {
        when(clock.instant()).thenReturn(TestData.NOW);
        limiter = new RateLimiter(clock, settings);
    }

    @Test
    void attemptOverTheLimitFromTheSettingGets429AndSaysWhenToRetry() {
        limiter.check(SIGNIN_IP, "a");
        limiter.check(SIGNIN_IP, "a");

        assertThatThrownBy(() -> limiter.check(SIGNIN_IP, "a"))
                .isInstanceOfSatisfying(ApiError.class, error -> {
                    org.assertj.core.api.Assertions.assertThat(error.getStatusCode().value()).isEqualTo(429);
                    org.assertj.core.api.Assertions.assertThat(error.getHeaders().getFirst("Retry-After"))
                            .isEqualTo("60");
                });
    }

    @Test
    void searchFromOneAddressIsRefusedAfterSixtyInAMinuteButOtherAddressesStillSearch() {
        for (int i = 0; i < 60; i++) {
            limiter.checkSearch("10.0.0.1");
        }

        assertThatThrownBy(() -> limiter.checkSearch("10.0.0.1")).isInstanceOf(ApiError.class);
        assertThatCode(() -> limiter.checkSearch("10.0.0.2")).doesNotThrowAnyException();
    }

    @Test
    void aLimitThatIsNotSetKeepsItsStandardValue() {
        for (int i = 0; i < 3; i++) {
            limiter.check(SIGNUP_EMAIL, "a");
        }

        assertThatThrownBy(() -> limiter.check(SIGNUP_EMAIL, "a")).isInstanceOf(ApiError.class);
    }

    @Test
    void eachPersonAndEachLimitIsCountedOnItsOwn() {
        limiter.check(SIGNIN_IP, "a");
        limiter.check(SIGNIN_IP, "a");

        assertThatCode(() -> limiter.check(SIGNIN_IP, "b")).doesNotThrowAnyException();
        assertThatCode(() -> limiter.check(SIGNUP_EMAIL, "a")).doesNotThrowAnyException();
    }

    @Test
    void countStartsAgainOnceTheTimeHasPassed() {
        limiter.check(SIGNIN_IP, "a");
        limiter.check(SIGNIN_IP, "a");
        when(clock.instant()).thenReturn(TestData.NOW.plusSeconds(61));

        assertThatCode(() -> limiter.check(SIGNIN_IP, "a")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ten", "10", "0/1m", "10/0m", "10/soon"})
    void anUnreadableLimitStopsTheStartAndNamesTheSetting(String value) {
        settings.setProperty("dogworld.rate-limit.reset-ip", value);

        assertThatThrownBy(() -> new RateLimiter(clock, settings))
                .hasMessageContaining("dogworld.rate-limit.reset-ip");
    }
}
