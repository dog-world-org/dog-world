package org.dogworld.accounts;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.dogworld.shared.SoftDeletable;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

/**
 * A row of user_token: an email verification link, a password reset link or a refresh token.
 * Only the hash of the token is kept.
 */
@Entity
@Table(name = "user_token")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update user_token set deleted_at = now() where id = ?")
class UserToken extends SoftDeletable {

    enum Purpose {
        VERIFY_EMAIL, RESET_PASSWORD, REFRESH
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Enumerated(EnumType.STRING)
    private Purpose purpose;

    private String tokenHash;

    private Instant expiresAt;

    private Instant usedAt;

    private Instant createdAt;

    // The fields below are for REFRESH only.

    private UUID familyId;

    private boolean rememberMe;

    private Instant sessionStartedAt;

    private String userAgent;

    private String ip;

    protected UserToken() {
    }

    private UserToken(AppUser user, Purpose purpose, String tokenHash, Instant createdAt, Instant expiresAt) {
        this.user = user;
        this.purpose = purpose;
        this.tokenHash = tokenHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    /** A token sent by email. */
    static UserToken emailLink(AppUser user, Purpose purpose, String tokenHash, Instant now, Instant expiresAt) {
        return new UserToken(user, purpose, tokenHash, now, expiresAt);
    }

    static UserToken refresh(AppUser user, String tokenHash, Instant now, Instant expiresAt, Session session) {
        UserToken token = new UserToken(user, Purpose.REFRESH, tokenHash, now, expiresAt);
        token.familyId = session.id();
        token.rememberMe = session.rememberMe();
        token.sessionStartedAt = session.startedAt();
        token.userAgent = session.device().userAgent();
        token.ip = session.device().ip();
        return token;
    }

    /** One sign-in on one device. It stays the same while its refresh token is replaced. */
    record Session(UUID id, boolean rememberMe, Instant startedAt, Device device) {
    }

    boolean isUsed() {
        return usedAt != null;
    }

    boolean isExpired(Instant now) {
        return expiresAt.isBefore(now);
    }

    void markUsed(Instant now) {
        usedAt = now;
    }

    AppUser getUser() {
        return user;
    }

    UUID getFamilyId() {
        return familyId;
    }

    boolean isRememberMe() {
        return rememberMe;
    }

    Instant getExpiresAt() {
        return expiresAt;
    }

    String getTokenHash() {
        return tokenHash;
    }

    Purpose getPurpose() {
        return purpose;
    }

    Instant getSessionStartedAt() {
        return sessionStartedAt;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    String getUserAgent() {
        return userAgent;
    }

    String getIp() {
        return ip;
    }
}
