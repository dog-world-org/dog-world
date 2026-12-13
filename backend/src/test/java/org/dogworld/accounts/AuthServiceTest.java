package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.dogworld.accounts.TestData.DEVICE;
import static org.dogworld.accounts.TestData.EMAIL;
import static org.dogworld.accounts.TestData.NOW;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Sign-in, refresh rotation and sign-out rules. The database is mocked. */
class AuthServiceTest {

    private static final String PASSWORD = "purple-kettle-runs-far";

    private final AppUserRepository users = mock();
    private final UserTokenRepository tokens = mock();
    private final JwtService jwtService = mock();
    private final PasswordEncoder passwords = spy(Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8());

    private AppUser user;
    private AuthService service;

    @BeforeEach
    void setUp() {
        user = TestData.user(7, Role.USER, passwords.encode(PASSWORD));
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        service = serviceAt(TestData.CLOCK);
    }

    private AuthService serviceAt(Clock clock) {
        return new AuthService(users, tokens, passwords, jwtService, TestData.PROPERTIES, clock);
    }

    @Test
    void signInStoresOnlyTheHashOfTheRefreshToken() {
        var result = service.signIn(EMAIL, PASSWORD, false, DEVICE).orElseThrow();

        UserToken saved = savedToken();
        assertThat(saved.getTokenHash()).isEqualTo(SecureTokens.hash(result.refreshToken()))
                .isNotEqualTo(result.refreshToken());
        assertThat(saved.getPurpose()).isEqualTo(UserToken.Purpose.REFRESH);
    }

    @Test
    void rememberMeKeepsTheSignInFor30Days() {
        service.signIn(EMAIL, PASSWORD, true, DEVICE);

        assertThat(savedToken().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(30)));
    }

    @Test
    void withoutRememberMeTheSignInLastsOneDay() {
        service.signIn(EMAIL, PASSWORD, false, DEVICE);

        assertThat(savedToken().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(1)));
    }

    @Test
    void wrongPasswordIsRefusedAndNothingIsStored() {
        assertThat(service.signIn(EMAIL, "wrong-password", false, DEVICE)).isEmpty();

        verify(tokens, never()).save(any());
    }

    @Test
    void unknownEmailStillDoesAPasswordCheckSoTimingRevealsNothing() {
        assertThat(service.signIn("nobody@example.org", PASSWORD, false, DEVICE)).isEmpty();

        verify(passwords).matches(anyString(), anyString());
    }

    @Test
    void disabledUserIsRefusedWithTheRightPassword() {
        TestData.setStatus(user, AppUser.Status.DISABLED);

        assertThat(service.signIn(EMAIL, PASSWORD, false, DEVICE)).isEmpty();
    }

    @Test
    void fiveWrongPasswordsLockTheAccountForExactly15Minutes() {
        for (int attempt = 0; attempt < 5; attempt++) {
            service.signIn(EMAIL, "wrong-password", false, DEVICE);
        }

        assertThat(service.signIn(EMAIL, PASSWORD, false, DEVICE)).isEmpty();
        var justBefore = Clock.fixed(NOW.plus(Duration.ofMinutes(15)).minusSeconds(1), ZoneOffset.UTC);
        assertThat(serviceAt(justBefore).signIn(EMAIL, PASSWORD, false, DEVICE)).isEmpty();
        var after = Clock.fixed(NOW.plus(Duration.ofMinutes(15)), ZoneOffset.UTC);
        assertThat(serviceAt(after).signIn(EMAIL, PASSWORD, false, DEVICE)).isPresent();
    }

    @Test
    void successfulSignInStartsTheFailedCountAgain() {
        for (int attempt = 0; attempt < 4; attempt++) {
            service.signIn(EMAIL, "wrong-password", false, DEVICE);
        }
        service.signIn(EMAIL, PASSWORD, false, DEVICE);

        service.signIn(EMAIL, "wrong-password", false, DEVICE);

        assertThat(service.signIn(EMAIL, PASSWORD, false, DEVICE)).isPresent();
    }

    @Test
    void refreshUsesUpTheTokenAndIssuesTheNextOneInTheSameSignIn() {
        UserToken current = stored("old", NOW.minusSeconds(3600), NOW.plusSeconds(3600), true);

        var result = service.refresh("old", DEVICE).orElseThrow();

        assertThat(current.isUsed()).isTrue();
        assertThat(result.refreshToken()).isNotEqualTo("old");
        UserToken next = savedToken();
        assertThat(next.getFamilyId()).isEqualTo(current.getFamilyId());
        assertThat(next.getSessionStartedAt()).isEqualTo(current.getSessionStartedAt());
        assertThat(next.isRememberMe()).isTrue();
    }

    @Test
    void reusedRefreshTokenRevokesWholeFamily() {
        UserToken current = stored("old", NOW, NOW.plusSeconds(3600), false);
        service.refresh("old", DEVICE);

        assertThat(service.refresh("old", DEVICE)).isEmpty();

        verify(tokens).deleteFamily(current.getFamilyId());
    }

    @Test
    void expiredRefreshTokenIsRefusedAndRemoved() {
        UserToken current = stored("old", NOW.minusSeconds(3600), NOW.minusSeconds(1), false);

        assertThat(service.refresh("old", DEVICE)).isEmpty();

        verify(tokens).deleteFamily(current.getFamilyId());
        verify(tokens, never()).save(any());
    }

    @Test
    void signInOlderThan90DaysCannotBeRefreshed() {
        stored("old", NOW.minus(Duration.ofDays(90)).minusSeconds(1), NOW.plusSeconds(3600), true);

        assertThat(service.refresh("old", DEVICE)).isEmpty();
    }

    @Test
    void refreshNeverExtendsPast90DaysFromSignIn() {
        stored("old", NOW.minus(Duration.ofDays(80)), NOW.plusSeconds(3600), true);

        service.refresh("old", DEVICE);

        assertThat(savedToken().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(10)));
    }

    @Test
    void disabledUserCannotRefresh() {
        stored("old", NOW, NOW.plusSeconds(3600), false);
        TestData.setStatus(user, AppUser.Status.DISABLED);

        assertThat(service.refresh("old", DEVICE)).isEmpty();
    }

    @Test
    void signOutDeletesThatSignInOnly() {
        UserToken current = stored("old", NOW, NOW.plusSeconds(3600), false);

        service.signOut("old");

        verify(tokens).deleteFamily(current.getFamilyId());
        verify(tokens, never()).deleteByPurpose(any(), any());
    }

    @Test
    void signOutEverywhereDeletesEveryRefreshTokenAndOutdatesAccessTokens() {
        when(users.findById(7L)).thenReturn(Optional.of(user));

        service.signOutAll(7L);

        verify(tokens).deleteByPurpose(7L, UserToken.Purpose.REFRESH);
        assertThat(user.getTokenVersion()).isEqualTo(1);
    }

    @Test
    void signingOutADeviceThatIsNotYoursReportsFailure() {
        UUID someoneElses = UUID.randomUUID();
        when(tokens.deleteSession(7L, someoneElses)).thenReturn(0);

        assertThat(service.signOutSession(7L, someoneElses)).isFalse();
    }

    @Test
    void cleanUpRemovesOnlyWhatHasExpiredByNow() {
        service.deleteExpiredTokens();

        verify(tokens).deleteExpired(NOW);
    }

    private UserToken stored(String token, java.time.Instant startedAt, java.time.Instant expiresAt,
            boolean rememberMe) {
        UserToken stored = TestData.refreshToken(user, token, startedAt, expiresAt, rememberMe);
        when(tokens.findByTokenHashAndPurpose(SecureTokens.hash(token), UserToken.Purpose.REFRESH))
                .thenReturn(Optional.of(stored));
        return stored;
    }

    private UserToken savedToken() {
        ArgumentCaptor<UserToken> saved = ArgumentCaptor.forClass(UserToken.class);
        verify(tokens).save(saved.capture());
        return saved.getValue();
    }
}
