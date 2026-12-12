package org.dogworld.accounts;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A row of user_token with purpose REFRESH. */
@Entity
@Table(name = "user_token")
class RefreshToken {

    static final String PURPOSE = "REFRESH";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    private String purpose = PURPOSE;

    private String tokenHash;

    private Instant expiresAt;

    private Instant usedAt;

    private UUID familyId;

    private boolean rememberMe;

    protected RefreshToken() {
    }

    RefreshToken(AppUser user, String tokenHash, Instant expiresAt, UUID familyId, boolean rememberMe) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.familyId = familyId;
        this.rememberMe = rememberMe;
    }

    boolean isUsed() {
        return usedAt != null;
    }

    boolean isExpired() {
        return expiresAt.isBefore(Instant.now());
    }

    void markUsed() {
        usedAt = Instant.now();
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
}
