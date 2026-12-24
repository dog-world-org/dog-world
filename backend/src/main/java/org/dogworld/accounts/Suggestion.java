package org.dogworld.accounts;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.dogworld.shared.SoftDeletable;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

/** "Report wrong info" or "suggest an edit", sent by a signed-in person with a verified email. */
@Entity
@Table(name = "suggestion")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update suggestion set deleted_at = now() where id = ?")
class Suggestion extends SoftDeletable {

    enum Target {
        PLACE, ARTICLE, FOOD, BREED, SHOP_LINK, OTHER
    }

    enum Status {
        OPEN, ACCEPTED, REJECTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    @Enumerated(EnumType.STRING)
    private Target targetType;

    private Long targetId;

    private String targetLabel = "";

    private String message;

    @Enumerated(EnumType.STRING)
    private Status status = Status.OPEN;

    private Long reviewerId;

    private String reviewerNote;

    private Instant reviewedAt;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    protected Suggestion() {
    }

    Suggestion(long userId, Target targetType, Long targetId, String targetLabel, String message) {
        this.userId = userId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.targetLabel = targetLabel == null ? "" : targetLabel;
        this.message = message;
    }

    Long getId() {
        return id;
    }

    Long getUserId() {
        return userId;
    }

    Target getTargetType() {
        return targetType;
    }

    Long getTargetId() {
        return targetId;
    }

    String getTargetLabel() {
        return targetLabel;
    }

    String getMessage() {
        return message;
    }

    Status getStatus() {
        return status;
    }

    String getReviewerNote() {
        return reviewerNote;
    }

    Instant getReviewedAt() {
        return reviewedAt;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    void review(Status status, String note, long reviewerId, Instant at) {
        this.status = status;
        this.reviewerNote = note;
        this.reviewerId = reviewerId;
        this.reviewedAt = at;
    }
}
