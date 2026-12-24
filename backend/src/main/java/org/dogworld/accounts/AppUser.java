package org.dogworld.accounts;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.dogworld.shared.SoftDeletable;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "app_user")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update app_user set deleted_at = now() where id = ?")
class AppUser extends SoftDeletable {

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

    private Instant adultConfirmedAt;

    private Instant lastLoginAt;

    private String privacyNoticeVersion;

    private Instant privacyAcceptedAt;

    /** jsonb: things the person saved, a list of {type, slug, title}. */
    @JdbcTypeCode(SqlTypes.JSON)
    private List<Map<String, String>> savedItems = List.of();

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    protected AppUser() {
    }

    AppUser(String email, String passwordHash, String displayName, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.role = role;
    }

    /** Sign-up requires the user to say they are 18 or older and to accept the privacy notice. */
    void acceptPrivacyNotice(String version, Instant now) {
        adultConfirmedAt = now;
        privacyNoticeVersion = version;
        privacyAcceptedAt = now;
    }

    void changePassword(String newPasswordHash) {
        passwordHash = newPasswordHash;
    }

    void rename(String newDisplayName) {
        displayName = newDisplayName;
    }

    boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    boolean isActive() {
        return status == Status.ACTIVE;
    }

    void loginSucceeded(Instant now) {
        lastLoginAt = now;
    }

    void changeRole(Role newRole) {
        role = newRole;
    }

    void changeStatus(Status newStatus) {
        status = newStatus;
    }

    Status getStatus() {
        return status;
    }

    /** Makes every access token issued before now stop working. */
    void raiseTokenVersion() {
        tokenVersion++;
    }

    void markEmailVerified(Instant now) {
        emailVerifiedAt = now;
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

    String getDisplayName() {
        return displayName;
    }

    Role getRole() {
        return role;
    }

    int getTokenVersion() {
        return tokenVersion;
    }

    List<Map<String, String>> getSavedItems() {
        return savedItems;
    }

    void changeSavedItems(List<Map<String, String>> items) {
        savedItems = List.copyOf(items);
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getEmailVerifiedAt() {
        return emailVerifiedAt;
    }

    Instant getLastLoginAt() {
        return lastLoginAt;
    }

    String getPrivacyNoticeVersion() {
        return privacyNoticeVersion;
    }

    Instant getPrivacyAcceptedAt() {
        return privacyAcceptedAt;
    }

    /**
     * "Delete my account" (DPDP erasure): the row stays, as every row does, but nothing in it points to the
     * person any more. The address can then be used for a new account.
     */
    void anonymise(String unusablePasswordHash) {
        email = "deleted-" + id + "@deleted.invalid";
        displayName = "Deleted user";
        passwordHash = unusablePasswordHash;
        savedItems = List.of();
        emailVerifiedAt = null;
        lastLoginAt = null;
        status = Status.DELETED;
        tokenVersion++;
    }
}
