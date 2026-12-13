package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.dogworld.accounts.TestData.EMAIL;
import static org.dogworld.accounts.TestData.NOW;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

/** Sign-up, email verification, password reset and change. The database and email are mocked. */
class AccountServiceTest {

    private static final String PASSWORD = "purple-kettle-runs-far";
    private static final String NEW_PASSWORD = "a-brand-new-passphrase";

    private final AppUserRepository users = mock();
    private final UserTokenRepository tokens = mock();
    private final EmailSender emails = mock();
    private final PasswordEncoder passwords = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    private final AccountService service = new AccountService(users, tokens, passwords, new PasswordRules(), emails,
            TestData.CLOCK, "https://dogworld.example", "notice-1");

    private AppUser user;

    @BeforeEach
    void setUp() {
        user = TestData.user(7, Role.USER, passwords.encode(PASSWORD));
    }

    @Test
    void signUpCreatesAnUnverifiedUserWithAHashedPasswordAndTheAcceptedNotice() {
        service.signUp(EMAIL, PASSWORD, "Asha");

        AppUser created = savedUser();
        assertThat(created.getRole()).isEqualTo(Role.USER);
        assertThat(created.isEmailVerified()).isFalse();
        assertThat(passwords.matches(PASSWORD, created.getPasswordHash())).isTrue();
        assertThat(ReflectionTestUtils.getField(created, "privacyNoticeVersion")).isEqualTo("notice-1");
        assertThat(ReflectionTestUtils.getField(created, "adultConfirmedAt")).isEqualTo(NOW);
    }

    @Test
    void signUpEmailsALinkThatLasts24HoursAndStoresOnlyItsHash() {
        service.signUp(EMAIL, PASSWORD, "Asha");

        String token = emailedToken(EMAIL, "https://dogworld.example/verify-email#token=");
        UserToken saved = savedToken();
        assertThat(saved.getTokenHash()).isEqualTo(SecureTokens.hash(token));
        assertThat(saved.getPurpose()).isEqualTo(UserToken.Purpose.VERIFY_EMAIL);
        assertThat(saved.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofHours(24)));
    }

    @Test
    void signUpForAnExistingEmailSavesAndSendsNothing() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        service.signUp(EMAIL, NEW_PASSWORD, "Impostor");

        verify(users, never()).save(any());
        verify(emails, never()).send(anyString(), anyString(), anyString());
        assertThat(passwords.matches(PASSWORD, user.getPasswordHash())).isTrue();
    }

    @Test
    void signUpWithACommonPasswordCreatesNoAccount() {
        assertThatThrownBy(() -> service.signUp(EMAIL, "password123", "Asha")).isInstanceOf(ApiError.class);

        verify(users, never()).save(any());
    }

    @Test
    void goodVerificationLinkMarksTheEmailVerifiedAndCannotBeUsedAgain() {
        stored(UserToken.Purpose.VERIFY_EMAIL, "link", NOW.plusSeconds(60));

        assertThat(service.verifyEmail("link")).isTrue();
        assertThat(user.isEmailVerified()).isTrue();
        assertThat(service.verifyEmail("link")).isFalse();
    }

    @Test
    void expiredVerificationLinkIsRefused() {
        stored(UserToken.Purpose.VERIFY_EMAIL, "link", NOW.minusSeconds(1));

        assertThat(service.verifyEmail("link")).isFalse();
        assertThat(user.isEmailVerified()).isFalse();
    }

    @Test
    void resendingReplacesEarlierLinksWithANewOne() {
        when(users.findById(7L)).thenReturn(Optional.of(user));

        service.resendVerification(7L);

        verify(tokens).deleteByPurpose(7L, UserToken.Purpose.VERIFY_EMAIL);
        emailedToken(EMAIL, "/verify-email#token=");
    }

    @Test
    void resetRequestForUnknownEmailSendsNothing() {
        service.requestPasswordReset("nobody@example.org");

        verify(emails, never()).send(anyString(), anyString(), anyString());
        verify(tokens, never()).save(any());
    }

    @Test
    void resetRequestEmailsALinkThatLasts30Minutes() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        service.requestPasswordReset(EMAIL);

        emailedToken(EMAIL, "/reset#token=");
        assertThat(savedToken().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
    }

    @Test
    void resetChangesThePasswordVerifiesTheEmailAndSignsOutEverywhere() {
        stored(UserToken.Purpose.RESET_PASSWORD, "link", NOW.plusSeconds(60));

        assertThat(service.resetPassword("link", NEW_PASSWORD)).isTrue();

        assertThat(passwords.matches(NEW_PASSWORD, user.getPasswordHash())).isTrue();
        assertThat(user.isEmailVerified()).isTrue();
        assertThat(user.getTokenVersion()).isEqualTo(1);
        verify(tokens).deleteByPurpose(7L, UserToken.Purpose.REFRESH);
        assertThat(service.resetPassword("link", "yet-another-passphrase")).isFalse();
    }

    @Test
    void weakNewPasswordLeavesTheResetLinkUsable() {
        UserToken link = stored(UserToken.Purpose.RESET_PASSWORD, "link", NOW.plusSeconds(60));

        assertThatThrownBy(() -> service.resetPassword("link", "password123")).isInstanceOf(ApiError.class);

        assertThat(link.isUsed()).isFalse();
    }

    @Test
    void expiredResetLinkIsRefused() {
        stored(UserToken.Purpose.RESET_PASSWORD, "link", NOW.minusSeconds(1));

        assertThat(service.resetPassword("link", NEW_PASSWORD)).isFalse();
        assertThat(passwords.matches(PASSWORD, user.getPasswordHash())).isTrue();
    }

    @Test
    void verificationLinkCannotResetThePassword() {
        stored(UserToken.Purpose.VERIFY_EMAIL, "link", NOW.plusSeconds(60));

        assertThat(service.resetPassword("link", NEW_PASSWORD)).isFalse();
    }

    @Test
    void changingThePasswordWithAWrongCurrentOneChangesNothing() {
        when(users.findById(7L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.changePassword(7L, UUID.randomUUID(), "wrong-password", NEW_PASSWORD))
                .extracting("body.properties.code")
                .isEqualTo("password.wrong_current");

        assertThat(passwords.matches(PASSWORD, user.getPasswordHash())).isTrue();
        verify(tokens, never()).deleteOtherSessions(any(), any());
    }

    @Test
    void changingThePasswordSignsOutEveryOtherDevice() {
        when(users.findById(7L)).thenReturn(Optional.of(user));
        UUID thisDevice = UUID.randomUUID();

        service.changePassword(7L, thisDevice, PASSWORD, NEW_PASSWORD);

        assertThat(passwords.matches(NEW_PASSWORD, user.getPasswordHash())).isTrue();
        verify(tokens).deleteOtherSessions(eq(7L), eq(thisDevice));
    }

    @Test
    void resetRequestForADisabledUserSendsNothing() {
        TestData.setStatus(user, AppUser.Status.DISABLED);
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        service.requestPasswordReset(EMAIL);

        verify(emails, never()).send(anyString(), anyString(), anyString());
        verify(tokens, never()).save(any());
    }

    @Test
    void resendingForAVerifiedEmailSendsNothing() {
        user.markEmailVerified(NOW);
        when(users.findById(7L)).thenReturn(Optional.of(user));

        service.resendVerification(7L);

        verify(emails, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void changingThePasswordCancelsAnyResetLinkStillInTheInbox() {
        when(users.findById(7L)).thenReturn(Optional.of(user));

        service.changePassword(7L, UUID.randomUUID(), PASSWORD, NEW_PASSWORD);

        verify(tokens).deleteByPurpose(7L, UserToken.Purpose.RESET_PASSWORD);
    }

    @Test
    void resettingThePasswordLiftsALockOut() {
        for (int attempt = 0; attempt < 5; attempt++) {
            user.loginFailed(NOW);
        }
        assertThat(user.isLocked(NOW)).isTrue();
        stored(UserToken.Purpose.RESET_PASSWORD, "link", NOW.plusSeconds(60));

        service.resetPassword("link", NEW_PASSWORD);

        assertThat(user.isLocked(NOW)).isFalse();
    }

    private UserToken stored(UserToken.Purpose purpose, String token, java.time.Instant expiresAt) {
        UserToken link = UserToken.emailLink(user, purpose, SecureTokens.hash(token), NOW, expiresAt);
        when(tokens.findByTokenHashAndPurpose(SecureTokens.hash(token), purpose)).thenReturn(Optional.of(link));
        return link;
    }

    private String emailedToken(String to, String linkStart) {
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(emails).send(eq(to), anyString(), text.capture());
        assertThat(text.getValue()).contains(linkStart);
        return text.getValue().substring(text.getValue().indexOf("#token=") + "#token=".length());
    }

    private AppUser savedUser() {
        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(saved.capture());
        // The database would give the new user an id.
        return saved.getValue();
    }

    private UserToken savedToken() {
        ArgumentCaptor<UserToken> saved = ArgumentCaptor.forClass(UserToken.class);
        verify(tokens).save(saved.capture());
        return saved.getValue();
    }
}
