package org.dogworld.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sign-up, email verification, password reset and change, and the user's own profile. */
@Service
@Transactional
class AccountService {

    private static final Duration VERIFY_LINK_TTL = Duration.ofHours(24);
    private static final Duration RESET_LINK_TTL = Duration.ofMinutes(30);
    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final AppUserRepository users;
    private final UserTokenRepository tokens;
    private final PasswordEncoder passwords;
    private final PasswordRules passwordRules;
    private final EmailSender emails;
    private final String publicUrl;
    private final String privacyNoticeVersion;
    private final Clock clock;

    AccountService(AppUserRepository users, UserTokenRepository tokens, PasswordEncoder passwords,
            PasswordRules passwordRules, EmailSender emails, Clock clock,
            @Value("${dogworld.public-url}") String publicUrl,
            @Value("${dogworld.privacy-notice-version}") String privacyNoticeVersion) {
        this.users = users;
        this.tokens = tokens;
        this.passwords = passwords;
        this.passwordRules = passwordRules;
        this.emails = emails;
        this.clock = clock;
        this.publicUrl = publicUrl;
        this.privacyNoticeVersion = privacyNoticeVersion;
    }

    /** Does nothing visible when the email already has an account, so nobody can find out who has one. */
    void signUp(String email, String password, String displayName) {
        passwordRules.check(password, email, displayName);
        // Hash before looking the email up, so both cases take about the same time.
        String passwordHash = passwords.encode(password);

        AppUser existing = users.findByEmail(email).orElse(null);
        if (existing != null) {
            log.debug("Sign-up for an email that already has an account (user {}). Nothing sent.", existing.getId());
            return;
        }
        AppUser user = new AppUser(email, passwordHash, displayName, Role.USER);
        user.acceptPrivacyNotice(privacyNoticeVersion, clock.instant());
        users.save(user);
        sendVerificationLink(user);
    }

    /** False when the link is wrong, used or too old. */
    boolean verifyEmail(String token) {
        UserToken link = useLink(token, UserToken.Purpose.VERIFY_EMAIL);
        if (link == null) {
            return false;
        }
        link.getUser().markEmailVerified(clock.instant());
        return true;
    }

    void resendVerification(Long userId) {
        AppUser user = users.findById(userId).orElseThrow();
        if (!user.isEmailVerified()) {
            sendVerificationLink(user);
        }
    }

    /** Does nothing visible when there is no such account. */
    void requestPasswordReset(String email) {
        users.findByEmail(email)
                .filter(AppUser::isActive)
                .ifPresent(user -> {
                    String link = newLink(user, UserToken.Purpose.RESET_PASSWORD, RESET_LINK_TTL, "/reset");
                    emails.send(user.getEmail(), "Reset your Dog World password",
                            "Open this link within 30 minutes to choose a new password:\n" + link);
                });
    }

    /** Sets a new password and signs out every device. False when the link is wrong, used or too old. */
    boolean resetPassword(String token, String newPassword) {
        String hash = SecureTokens.hash(token);
        UserToken link = tokens.findByTokenHashAndPurpose(hash, UserToken.Purpose.RESET_PASSWORD).orElse(null);
        if (link == null || link.isUsed() || link.isExpired(clock.instant()) || !link.getUser().isActive()) {
            return false;
        }
        AppUser user = link.getUser();
        // Checked before the link is used up, so the user can try another password.
        passwordRules.check(newPassword, user.getEmail(), user.getDisplayName());
        link.markUsed(clock.instant());
        user.changePassword(passwords.encode(newPassword));
        // Opening a link sent to the address proves it is theirs.
        user.markEmailVerified(clock.instant());
        user.raiseTokenVersion();
        tokens.deleteByPurpose(user.getId(), UserToken.Purpose.REFRESH, user.getId(), clock.instant());
        return true;
    }

    /** Signs out the other devices. The one with keepSession stays signed in. */
    void changePassword(Long userId, UUID keepSession, String currentPassword, String newPassword) {
        AppUser user = users.findById(userId).orElseThrow();
        if (!passwords.matches(currentPassword, user.getPasswordHash())) {
            throw ApiError.badRequest("password.wrong_current", "The current password is wrong.");
        }
        passwordRules.check(newPassword, user.getEmail(), user.getDisplayName());
        user.changePassword(passwords.encode(newPassword));
        tokens.deleteOtherSessions(userId, keepSession, clock.instant());
        tokens.deleteByPurpose(userId, UserToken.Purpose.RESET_PASSWORD, userId, clock.instant());
    }

    @Transactional(readOnly = true)
    AppUser find(Long userId) {
        return users.findById(userId).orElseThrow();
    }

    AppUser rename(Long userId, String displayName) {
        AppUser user = users.findById(userId).orElseThrow();
        user.rename(displayName);
        return user;
    }

    private void sendVerificationLink(AppUser user) {
        String link = newLink(user, UserToken.Purpose.VERIFY_EMAIL, VERIFY_LINK_TTL, "/verify-email");
        emails.send(user.getEmail(), "Verify your Dog World email",
                "Open this link within 24 hours to verify your email:\n" + link);
    }

    /** Only the newest link of each kind works. */
    private String newLink(AppUser user, UserToken.Purpose purpose, Duration ttl, String page) {
        tokens.deleteByPurpose(user.getId(), purpose, user.getId(), clock.instant());
        String token = SecureTokens.random();
        Instant now = clock.instant();
        tokens.save(UserToken.emailLink(user, purpose, SecureTokens.hash(token), now, now.plus(ttl)));
        // After "#" the token is not sent to the server with the page request, so it stays out of access logs.
        return publicUrl + page + "#token=" + token;
    }

    private UserToken useLink(String token, UserToken.Purpose purpose) {
        UserToken link = tokens.findByTokenHashAndPurpose(SecureTokens.hash(token), purpose).orElse(null);
        if (link == null || link.isUsed() || link.isExpired(clock.instant())) {
            return null;
        }
        link.markUsed(clock.instant());
        return link;
    }
}
