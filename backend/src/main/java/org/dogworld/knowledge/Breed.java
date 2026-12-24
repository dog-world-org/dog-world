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

/** A breed page. Indian breeds come first (position). */
@Entity
@Table(name = "breed")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update breed set deleted_at = now() where id = ?")
class Breed extends SoftDeletable {

    enum Size {
        SMALL, MEDIUM, LARGE
    }

    enum Level {
        LOW, MEDIUM, HIGH
    }

    enum Coat {
        SHORT, MEDIUM, LONG
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String slug;

    private String name;

    @JdbcTypeCode(SqlTypes.ARRAY)
    private String[] aliases = {};

    private boolean isIndian;

    @Enumerated(EnumType.STRING)
    private Size size;

    @Enumerated(EnumType.STRING)
    private Level energy;

    @Enumerated(EnumType.STRING)
    private Coat coat;

    @Enumerated(EnumType.STRING)
    private Level heatTolerance;

    private boolean apartmentFit;

    /** jsonb {min, max} */
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Number> weightKg = Map.<String, Number>of();

    /** jsonb {min, max} */
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Number> lifespanYears = Map.<String, Number>of();

    private String origin = "";

    private String tagline = "";

    /** jsonb: overview, food, care, india. */
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> tabs = Map.of();

    /** jsonb: [{kind: DISEASE | ALLERGY | FOOD, name, note}] */
    @JdbcTypeCode(SqlTypes.JSON)
    private List<Map<String, String>> healthItems = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    private List<Map<String, Object>> photos = List.of();

    private String tone = "#e5e7eb";

    private int position;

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

    protected Breed() {
    }

    Breed(String slug, String name, Size size, Level energy, Coat coat, Level heatTolerance) {
        this.slug = slug;
        this.name = name;
        this.size = size;
        this.energy = energy;
        this.coat = coat;
        this.heatTolerance = heatTolerance;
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

    boolean isIndian() {
        return isIndian;
    }

    Size getSize() {
        return size;
    }

    Level getEnergy() {
        return energy;
    }

    Coat getCoat() {
        return coat;
    }

    Level getHeatTolerance() {
        return heatTolerance;
    }

    boolean isApartmentFit() {
        return apartmentFit;
    }

    Map<String, Number> getWeightKg() {
        return weightKg;
    }

    Map<String, Number> getLifespanYears() {
        return lifespanYears;
    }

    String getOrigin() {
        return origin;
    }

    String getTagline() {
        return tagline;
    }

    Map<String, String> getTabs() {
        return tabs;
    }

    List<Map<String, String>> getHealthItems() {
        return healthItems;
    }

    List<Map<String, Object>> getPhotos() {
        return photos;
    }

    void addPhoto(Map<String, Object> photo, long by) {
        var more = new java.util.ArrayList<>(photos);
        more.add(photo);
        photos = List.copyOf(more);
        updatedBy = by;
    }

    /** Takes the photo off the page. Returns false when the breed has no such photo. */
    boolean removePhoto(long mediaId, long by) {
        var fewer = photos.stream().filter(p -> !isPhoto(p, mediaId)).toList();
        if (fewer.size() == photos.size()) {
            return false;
        }
        photos = fewer;
        updatedBy = by;
        return true;
    }

    static boolean isPhoto(Map<String, Object> photo, long mediaId) {
        return photo.get("media_id") instanceof Number id && id.longValue() == mediaId;
    }

    String getTone() {
        return tone;
    }

    int getPosition() {
        return position;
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

    void apply(KnowledgeAdmin.BreedForm form, long by) {
        if (id == null) {
            createdBy = by;
        }
        slug = form.slug();
        name = form.name();
        aliases = form.aliases().toArray(String[]::new);
        isIndian = form.indian();
        size = form.size();
        energy = form.energy();
        coat = form.coat();
        heatTolerance = form.heatTolerance();
        apartmentFit = form.apartmentFit();
        weightKg = Map.<String, Number>of("min", form.weightKgMin(), "max", form.weightKgMax());
        lifespanYears = Map.<String, Number>of("min", form.lifespanMin(), "max", form.lifespanMax());
        origin = form.origin() == null ? "" : form.origin();
        tagline = form.tagline() == null ? "" : form.tagline();
        tabs = Map.copyOf(form.tabs());
        healthItems = List.copyOf(form.healthItems());
        tone = form.tone() == null ? "#e5e7eb" : form.tone();
        position = form.position();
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
