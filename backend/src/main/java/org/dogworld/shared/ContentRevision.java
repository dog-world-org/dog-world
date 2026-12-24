package org.dogworld.shared;

import java.time.Instant;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

/** A copy of a content row as it was after one admin save. */
@Entity
@Table(name = "content_revision")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update content_revision set deleted_at = now() where id = ?")
class ContentRevision extends SoftDeletable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String targetType;

    private long targetId;

    private int version;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> snapshot;

    private Long editorId;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    protected ContentRevision() {
    }

    ContentRevision(String targetType, long targetId, int version, Map<String, Object> snapshot, Long editorId) {
        this.targetType = targetType;
        this.targetId = targetId;
        this.version = version;
        this.snapshot = snapshot;
        this.editorId = editorId;
    }

    int getVersion() {
        return version;
    }

    Map<String, Object> getSnapshot() {
        return snapshot;
    }

    Long getEditorId() {
        return editorId;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
