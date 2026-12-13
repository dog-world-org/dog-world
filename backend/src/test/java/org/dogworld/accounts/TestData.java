package org.dogworld.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import org.springframework.test.util.ReflectionTestUtils;

/** Objects the unit tests share. */
final class TestData {

    static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");
    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    static final String EMAIL = "asha@example.org";
    static final Device DEVICE = new Device("test browser", "203.0.113.x");

    static final JwtProperties PROPERTIES = new JwtProperties("a-test-secret-that-is-long-enough-for-hs256",
            "dogworld", Duration.ofMinutes(15), Duration.ofDays(30), Duration.ofDays(1), Duration.ofDays(90),
            true, false);

    private TestData() {
    }

    static AppUser user(long id, Role role, String passwordHash) {
        AppUser user = new AppUser(EMAIL, passwordHash, "Asha", role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    static void setStatus(AppUser user, AppUser.Status status) {
        ReflectionTestUtils.setField(user, "status", status);
    }

    /** The current refresh token of a sign-in that started and was last refreshed at the given times. */
    static UserToken refreshToken(AppUser user, String token, Instant startedAt, Instant expiresAt,
            boolean rememberMe) {
        var session = new UserToken.Session(UUID.randomUUID(), rememberMe, startedAt, DEVICE);
        return UserToken.refresh(user, SecureTokens.hash(token), startedAt, expiresAt, session);
    }
}
