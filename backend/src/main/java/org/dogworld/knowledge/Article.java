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

/** A row of the article table: first aid guides, street dog law guide sections, the FAQs and plain pages. */
@Entity
@Table(name = "article")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update article set deleted_at = now() where id = ?")
class Article extends SoftDeletable {

    enum Kind {
        FIRST_AID, LAW_GUIDE, GENERAL, LEGAL_FAQ, FAQ, PAGE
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

    /** Words a worried person might type ("vomiting", "zeher"); a PostgreSQL text[]. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    private String[] signs = {};

    /** Go to a vet now: listed first, and on the Emergency page. */
    private boolean urgent;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> redFlags = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> steps = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> donts = List.of();

    private String canWait = "";

    private Long createdBy;

    private Long updatedBy;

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

    Long getId() {
        return id;
    }

    Kind getKind() {
        return kind;
    }

    Status getStatus() {
        return status;
    }

    String getSummary() {
        return summary;
    }

    int getPosition() {
        return position;
    }

    List<String> getSigns() {
        return List.of(signs);
    }

    boolean isUrgent() {
        return urgent;
    }

    List<String> getRedFlags() {
        return redFlags;
    }

    List<String> getSteps() {
        return steps;
    }

    List<String> getDonts() {
        return donts;
    }

    String getCanWait() {
        return canWait;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    /** Copies an admin's edit onto the row. The status changes only through {@link #changeStatus}. */
    void apply(KnowledgeAdmin.ArticleForm form, long by) {
        if (id == null) {
            createdBy = by;
        }
        kind = form.kind();
        slug = form.slug();
        title = form.title();
        topic = form.topic();
        needsVet = form.needsVet();
        summary = form.summary() == null ? "" : form.summary();
        body = form.body() == null ? "" : form.body();
        position = form.position();
        signs = form.signs().toArray(String[]::new);
        urgent = form.urgent();
        redFlags = List.copyOf(form.redFlags());
        steps = List.copyOf(form.steps());
        donts = List.copyOf(form.donts());
        canWait = form.canWait() == null ? "" : form.canWait();
        reviewer = form.reviewer() == null ? Map.of() : Map.copyOf(form.reviewer());
        reviewedAt = form.reviewedAt();
        lastReviewed = form.lastReviewed();
        sources = Sources.clean(form.sources());
        updatedBy = by;
    }

    void changeStatus(Status status, long by) {
        this.status = status;
        this.updatedBy = by;
    }

    /** A vet's sign-off: their name (and registration number) and the day they reviewed it. */
    void recordReview(Map<String, Object> reviewer, LocalDate on, long by) {
        this.reviewer = Map.copyOf(reviewer);
        this.reviewedAt = on;
        this.updatedBy = by;
        this.lastReviewed = on;
    }
}
