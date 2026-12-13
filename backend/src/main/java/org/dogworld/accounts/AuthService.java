package org.dogworld.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sign-ins and their refresh tokens. A refresh token works once: using it gives the next one in the same family.
 * If an old one shows up again, someone has a copy, so the whole family is deleted.
 * Failures are returned as empty, not thrown, so that the database changes are kept.
 */
@Service
@Transactional
class AuthService {

    record Tokens(String accessToken, String refreshToken, Duration cookieTtl, boolean rememberMe) {
    }

    private final AppUserRepository users;
    private final UserTokenRepository tokens;
    private final PasswordEncoder passwords;
    private final JwtService jwtService;
    private final JwtProperties properties;
    private final Clock clock;
    private final String unknownUserHash;

    AuthService(AppUserRepository users, UserTokenRepository tokens, PasswordEncoder passwords,
            JwtService jwtService, JwtProperties properties, Clock clock) {
        this.users = users;
        this.tokens = tokens;
        this.passwords = passwords;
        this.jwtService = jwtService;
        this.properties = properties;
        this.clock = clock;
        this.unknownUserHash = passwords.encode("no such user");
    }

    Optional<Tokens> signIn(String email, String password, boolean rememberMe, Device device) {
        AppUser user = users.findByEmail(email).orElse(null);
        // Check a password even for unknown emails, so the response time does not reveal who has an account.
        boolean passwordMatches = passwords.matches(password, user == null ? unknownUserHash : user.getPasswordHash());
        if (user == null || !user.isActive() || !passwordMatches) {
            return Optional.empty();
        }
        user.loginSucceeded(clock.instant());
        var session = new UserToken.Session(UUID.randomUUID(), rememberMe, clock.instant(), device);
        return Optional.of(issueTokens(user, session));
    }

    Optional<Tokens> refresh(String refreshToken, Device device) {
        UserToken current = find(refreshToken).orElse(null);
        if (current == null) {
            return Optional.empty();
        }
        Instant latestEnd = current.getSessionStartedAt().plus(properties.maxSession());
        if (current.isUsed() || current.isExpired(clock.instant()) || latestEnd.isBefore(clock.instant())
                || !current.getUser().isActive()) {
            // The app ends it, not a person.
            tokens.deleteFamily(current.getFamilyId(), null, clock.instant());
            return Optional.empty();
        }
        current.markUsed(clock.instant());
        var session = new UserToken.Session(
                current.getFamilyId(), current.isRememberMe(), current.getSessionStartedAt(), device);
        return Optional.of(issueTokens(current.getUser(), session));
    }

    void signOut(String refreshToken) {
        find(refreshToken).ifPresent(token ->
                tokens.deleteFamily(token.getFamilyId(), token.getUser().getId(), clock.instant()));
    }

    void signOutAll(Long userId) {
        users.findById(userId).ifPresent(AppUser::raiseTokenVersion);
        tokens.deleteByPurpose(userId, UserToken.Purpose.REFRESH, userId, clock.instant());
    }

    /** False when the sign-in does not exist or belongs to someone else. */
    boolean signOutSession(Long userId, UUID sessionId) {
        return tokens.deleteSession(userId, sessionId, clock.instant()) > 0;
    }

    @Transactional(readOnly = true)
    List<UserToken> sessions(Long userId) {
        return tokens.findSessions(userId, clock.instant());
    }

    @Scheduled(cron = "0 30 3 * * *")
    void deleteExpiredTokens() {
        tokens.deleteExpired(clock.instant());
    }

    private Optional<UserToken> find(String refreshToken) {
        return tokens.findByTokenHashAndPurpose(SecureTokens.hash(refreshToken), UserToken.Purpose.REFRESH);
    }

    private Tokens issueTokens(AppUser user, UserToken.Session session) {
        String refreshToken = SecureTokens.random();
        Duration ttl = session.rememberMe() ? properties.refreshTtl() : properties.shortRefreshTtl();
        Instant now = clock.instant();
        Instant expiresAt = now.plus(ttl);
        Instant latestEnd = session.startedAt().plus(properties.maxSession());
        if (latestEnd.isBefore(expiresAt)) {
            expiresAt = latestEnd;
        }

        tokens.save(UserToken.refresh(user, SecureTokens.hash(refreshToken), now, expiresAt, session));
        return new Tokens(jwtService.accessToken(user, session.id()), refreshToken,
                Duration.between(now, expiresAt), session.rememberMe());
    }
}
