package org.dogworld.knowledge;

import java.time.Instant;
import java.time.LocalDate;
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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/** A row of the article table: for now the legal FAQ, later first aid and law guides. */
@Entity
@Table(name = "article")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update article set deleted_at = now() where id = ?")
class Article extends SoftDeletable {

    enum Kind {
        FIRST_AID, LAW_GUIDE, GENERAL, LEGAL_FAQ, FAQ
    }

    enum Status {
        DRAFT, IN_REVIEW, PUBLISHED, ARCHIVED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Kind kind;

    private String slug;

    private String title;

    /** RESCUE, STERILISATION, FEEDING or NEIGHBOURS for a general FAQ; empty for the legal FAQ. */
    private String topic;

    /** Medical content: shows "vet review pending" until a reviewer is recorded. */
    private boolean needsVet;

    private String summary = "";

    /** Plain paragraphs separated by a blank line. */
    @Column(name = "body_md")
    private String body;

    @Enumerated(EnumType.STRING)
    private Status status = Status.DRAFT;

    private int position;

    private String locale = "en";

    /** jsonb: "name" and "registration_no" of whoever signed it off. Empty until then. */
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> reviewer = Map.of();

    private LocalDate reviewedAt;

    private LocalDate lastReviewed;

    /** jsonb: a list of {"url", "title", "date"}. */
    @JdbcTypeCode(SqlTypes.JSON)
    private List<Map<String, String>> sources = List.of();

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    protected Article() {
    }

    Article(Kind kind, String slug, String title, String body, LocalDate lastReviewed) {
        this.kind = kind;
        this.slug = slug;
        this.title = title;
        this.body = body;
        this.lastReviewed = lastReviewed;
    }

    String getSlug() {
        return slug;
    }

    String getTopic() {
        return topic;
    }

    boolean isNeedsVet() {
        return needsVet;
    }

    String getTitle() {
        return title;
    }

    String getBody() {
        return body;
    }

    Map<String, Object> getReviewer() {
        return reviewer;
    }

    LocalDate getReviewedAt() {
        return reviewedAt;
    }

    LocalDate getLastReviewed() {
        return lastReviewed;
    }

    List<Map<String, String>> getSources() {
        return sources;
    }
}
