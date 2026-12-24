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

/** One food or plant in "Is it safe?". */
@Entity
@Table(name = "food_item")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update food_item set deleted_at = now() where id = ?")
class FoodItem extends SoftDeletable {

    enum Verdict {
        SAFE, CAUTION, TOXIC
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String slug;

    private String name;

    @JdbcTypeCode(SqlTypes.ARRAY)
    private String[] aliases = {};

    @Enumerated(EnumType.STRING)
    private Verdict verdict;

    private String why;

    private String symptoms = "";

    private String whatToDo = "";

    private String guideSlug;

    @Enumerated(EnumType.STRING)
    private Article.Status status = Article.Status.DRAFT;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> reviewer = Map.of();

    private LocalDate reviewedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<Map<String, String>> sources = List.of();

    private Long createdBy;

    private Long updatedBy;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    protected FoodItem() {
    }

    FoodItem(String slug, String name, Verdict verdict, String why) {
        this.slug = slug;
        this.name = name;
        this.verdict = verdict;
        this.why = why;
    }

    Long getId() {
        return id;
    }

    String getSlug() {
        return slug;
    }

    String getName() {
        return name;
    }

    List<String> getAliases() {
        return List.of(aliases);
    }

    Verdict getVerdict() {
        return verdict;
    }

    String getWhy() {
        return why;
    }

    String getSymptoms() {
        return symptoms;
    }

    String getWhatToDo() {
        return whatToDo;
    }

    String getGuideSlug() {
        return guideSlug;
    }

    Article.Status getStatus() {
        return status;
    }

    Map<String, Object> getReviewer() {
        return reviewer;
    }

    LocalDate getReviewedAt() {
        return reviewedAt;
    }

    List<Map<String, String>> getSources() {
        return sources;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    void apply(KnowledgeAdmin.FoodForm form, long by) {
        if (id == null) {
            createdBy = by;
        }
        slug = form.slug();
        name = form.name();
        aliases = form.aliases().toArray(String[]::new);
        verdict = form.verdict();
        why = form.why();
        symptoms = form.symptoms() == null ? "" : form.symptoms();
        whatToDo = form.whatToDo() == null ? "" : form.whatToDo();
        guideSlug = form.guideSlug() == null || form.guideSlug().isBlank() ? null : form.guideSlug();
        reviewer = form.reviewer() == null ? Map.of() : Map.copyOf(form.reviewer());
        reviewedAt = form.reviewedAt();
        sources = Sources.clean(form.sources());
        updatedBy = by;
    }

    void changeStatus(Article.Status status, long by) {
        this.status = status;
        this.updatedBy = by;
    }

    /** A vet's sign-off: their name (and registration number) and the day they reviewed it. */
    void recordReview(Map<String, Object> reviewer, LocalDate on, long by) {
        this.reviewer = Map.copyOf(reviewer);
        this.reviewedAt = on;
        this.updatedBy = by;
    }
}
