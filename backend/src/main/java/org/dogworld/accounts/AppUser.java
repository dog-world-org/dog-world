package org.dogworld.accounts;

import java.time.Duration;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_user")
class AppUser {

    private static final int MAX_FAILED_LOGINS = 5;
    private static final Duration LOCK_TIME = Duration.ofMinutes(15);

    enum Status {
        ACTIVE, DISABLED, DELETED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "citext")
    private String email;

    private String passwordHash;

    private String displayName;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;

    private int tokenVersion;

    private Instant emailVerifiedAt;

    private Instant lastLoginAt;

    private int failedLogins;

    private Instant lockedUntil;

    protected AppUser() {
    }

    AppUser(String email, String passwordHash, String displayName, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.role = role;
    }

    boolean isActive() {
        return status == Status.ACTIVE;
    }

    boolean isLocked() {
        return lockedUntil != null && lockedUntil.isAfter(Instant.now());
    }

    void loginFailed() {
        failedLogins++;
        if (failedLogins >= MAX_FAILED_LOGINS) {
            lockedUntil = Instant.now().plus(LOCK_TIME);
            failedLogins = 0;
        }
    }

    void loginSucceeded() {
        failedLogins = 0;
        lockedUntil = null;
        lastLoginAt = Instant.now();
    }

    /** Makes access tokens issued before now fail the admin check. */
    void raiseTokenVersion() {
        tokenVersion++;
    }

    void markEmailVerified() {
        emailVerifiedAt = Instant.now();
    }

    Long getId() {
        return id;
    }

    String getEmail() {
        return email;
    }

    String getPasswordHash() {
        return passwordHash;
    }

    Role getRole() {
        return role;
    }

    int getTokenVersion() {
        return tokenVersion;
    }
}
