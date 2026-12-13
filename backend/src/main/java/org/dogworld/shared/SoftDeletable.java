package org.dogworld.shared;

import java.time.Instant;

import jakarta.persistence.MappedSuperclass;

/**
 * A row that is never removed, only marked as deleted. Each entity adds
 * {@code @SQLRestriction("deleted_at is null")} so that deleted rows are not read, and
 * {@code @SQLDelete} so that even a repository delete only marks the row.
 */
@MappedSuperclass
public abstract class SoftDeletable {

    private Instant deletedAt;

    /** The user who deleted it, or null when the app did (for example an expired token). */
    private Long deletedBy;

    public void markDeleted(Long by, Instant now) {
        deletedAt = now;
        deletedBy = by;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public Long getDeletedBy() {
        return deletedBy;
    }
}
