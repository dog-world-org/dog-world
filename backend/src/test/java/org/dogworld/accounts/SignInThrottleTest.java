package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.dogworld.accounts.TestData.NOW;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Three free tries, then 1s, 2s, 4s ... up to 15 minutes; an address is locked after 20 failures. */
class SignInThrottleTest {

    private static final String EMAIL = "asha@example.org";
    private static final String HOME = "203.0.113.7";
    private static final String STRANGER = "198.51.100.9";

    private final Clock clock = mock();
    private final SignInThrottle throttle = new SignInThrottle(clock,
            new SignInProperties(3, Duration.ofSeconds(1), Duration.ofMinutes(15), 20, Duration.ofMinutes(15)));
    private Instant now = NOW;

    @BeforeEach
    void startAtAFixedTime() {
        at(NOW);
    }

    @Test
    void theFirstThreeWrongPasswordsCauseNoWait() {
        fail(EMAIL, HOME, 3);

        assertThat(waitFor(EMAIL, HOME)).isZero();
    }

    @Test
    void eachFurtherWrongPasswordDoublesTheWait() {
        fail(EMAIL, HOME, 4);
        assertThat(waitFor(EMAIL, HOME)).isEqualTo(1);

        for (long expected : new long[] {2, 4, 8, 16}) {
            at(now.plusSeconds(60));
            fail(EMAIL, HOME, 1);
            assertThat(waitFor(EMAIL, HOME)).isEqualTo(expected);
        }
    }

    @Test
    void theWaitNeverGrowsPast15Minutes() {
        for (int i = 0; i < 19; i++) {
            fail(EMAIL, HOME, 1);
            at(now.plus(Duration.ofHours(1)));
        }
        fail(EMAIL, HOME, 1);

        assertThat(waitFor(EMAIL, HOME)).isEqualTo(900);
    }

    @Test
    void theWaitEnds() {
        fail(EMAIL, HOME, 4);

        at(now.plusSeconds(1));

        assertThat(waitFor(EMAIL, HOME)).isZero();
    }

    @Test
    void aStrangersGuessesDoNotSlowDownTheOwner() {
        fail(EMAIL, STRANGER, 12);

        assertThat(waitFor(EMAIL, STRANGER)).isPositive();
        assertThat(waitFor(EMAIL, HOME)).isZero();
    }

    @Test
    void spellingTheEmailDifferentlyDoesNotAvoidTheWait() {
        fail(EMAIL, HOME, 4);

        assertThat(waitFor(" ASHA@Example.org ", HOME)).isPositive();
    }

    @Test
    void theRightPasswordStartsTheCountAgain() {
        fail(EMAIL, HOME, 3);
        throttle.succeeded(EMAIL, HOME);

        fail(EMAIL, HOME, 1);

        assertThat(waitFor(EMAIL, HOME)).isZero();
    }

    @Test
    void twentyWrongPasswordsOnAnyEmailsLockTheAddressFor15Minutes() {
        for (int i = 0; i < 19; i++) {
            fail("user" + i + "@example.org", STRANGER, 1);
        }
        assertThat(waitFor("new@example.org", STRANGER)).isZero();

        fail("user19@example.org", STRANGER, 1);

        assertThat(waitFor("new@example.org", STRANGER)).isEqualTo(900);
        assertThat(waitFor("new@example.org", HOME)).isZero();
        at(now.plus(Duration.ofMinutes(15)));
        assertThat(waitFor("new@example.org", STRANGER)).isZero();
    }

    @Test
    void signingInToYourOwnAccountDoesNotResetTheAddressCount() {
        for (int i = 0; i < 19; i++) {
            fail("user" + i + "@example.org", STRANGER, 1);
        }
        throttle.succeeded("mine@example.org", STRANGER);

        fail("another@example.org", STRANGER, 1);

        assertThat(waitFor("new@example.org", STRANGER)).isPositive();
    }

    private void at(Instant time) {
        now = time;
        when(clock.instant()).thenReturn(time);
    }

    private void fail(String email, String ip, int times) {
        for (int i = 0; i < times; i++) {
            throttle.failed(email, ip);
        }
    }

    /** Seconds this address has to wait before trying this email; 0 when it may try now. */
    private long waitFor(String email, String ip) {
        try {
            throttle.check(email, ip);
            return 0;
        } catch (ApiError error) {
            assertThat(error.getStatusCode().value()).isEqualTo(429);
            return Long.parseLong(error.getHeaders().getFirst("Retry-After"));
        }
    }
}
