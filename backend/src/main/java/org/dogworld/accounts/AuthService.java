package org.dogworld.accounts;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sign-in and refresh tokens. A refresh token works once: using it gives the next one in the same family.
 * If an old one shows up again, someone has a copy, so the whole family is deleted.
 * Failures are returned as empty, not thrown, so that the database changes are kept.
 */
@Service
@Transactional
class AuthService {

    record Tokens(String accessToken, String refreshToken, Duration refreshTtl, boolean rememberMe) {
    }

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwords;
    private final JwtService jwtService;
    private final JwtProperties properties;
    private final String unknownUserHash;

    AuthService(AppUserRepository users, RefreshTokenRepository refreshTokens, PasswordEncoder passwords,
            JwtService jwtService, JwtProperties properties) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwords = passwords;
        this.jwtService = jwtService;
        this.properties = properties;
        this.unknownUserHash = passwords.encode("no such user");
    }

    Optional<Tokens> signIn(String email, String password, boolean rememberMe) {
        AppUser user = users.findByEmail(email).orElse(null);
        // Check a password even for unknown emails, so the response time does not reveal who has an account.
        boolean passwordMatches = passwords.matches(password, user == null ? unknownUserHash : user.getPasswordHash());
        if (user == null || !user.isActive() || user.isLocked()) {
            return Optional.empty();
        }
        if (!passwordMatches) {
            user.loginFailed();
            return Optional.empty();
        }
        user.loginSucceeded();
        refreshTokens.deleteExpired(user.getId(), Instant.now());
        return Optional.of(issueTokens(user, UUID.randomUUID(), rememberMe));
    }

    Optional<Tokens> refresh(String refreshToken) {
        RefreshToken current = find(refreshToken).orElse(null);
        if (current == null) {
            return Optional.empty();
        }
        if (current.isUsed() || current.isExpired() || !current.getUser().isActive()) {
            refreshTokens.deleteFamily(current.getFamilyId());
            return Optional.empty();
        }
        current.markUsed();
        return Optional.of(issueTokens(current.getUser(), current.getFamilyId(), current.isRememberMe()));
    }

    void signOut(String refreshToken) {
        find(refreshToken).ifPresent(token -> refreshTokens.deleteFamily(token.getFamilyId()));
    }

    void signOutEverywhere(Long userId) {
        users.findById(userId).ifPresent(AppUser::raiseTokenVersion);
        refreshTokens.deleteAllOfUser(userId);
    }

    private Optional<RefreshToken> find(String refreshToken) {
        return refreshTokens.findByTokenHashAndPurpose(hash(refreshToken), RefreshToken.PURPOSE);
    }

    private Tokens issueTokens(AppUser user, UUID familyId, boolean rememberMe) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Duration ttl = rememberMe ? properties.refreshTtl() : properties.shortRefreshTtl();

        refreshTokens.save(new RefreshToken(user, hash(refreshToken), Instant.now().plus(ttl), familyId, rememberMe));
        return new Tokens(jwtService.accessToken(user), refreshToken, ttl, rememberMe);
    }

    /** A fast hash is enough here: the token is 256 random bits, so it cannot be guessed. */
    static String hash(String token) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha256.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
