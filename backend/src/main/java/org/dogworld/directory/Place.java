package org.dogworld.directory;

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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/** A row of the place table: a hospital, clinic, rescue group, ambulance, helpline and so on. */
@Entity
@Table(name = "place")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update place set deleted_at = now() where id = ?")
class Place extends SoftDeletable {

    enum Type {
        HOSPITAL, CLINIC, RESCUE, AMBULANCE, SHELTER, HELPLINE, NGO, FEEDING_SPOT, LEGAL_AID, LAWYER, GROOMER, HOME_VET
    }

    enum Status {
        DRAFT, PUBLISHED, ARCHIVED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Type type;

    private String slug;

    private String name;

    @Enumerated(EnumType.STRING)
    private Status status = Status.DRAFT;

    private String city;

    private String area;

    private String ward;

    private String address;

    private Double latitude;

    private Double longitude;

    /** A PostgreSQL text[]. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    private String[] phones = {};

    private String whatsapp;

    private String website;

    /** jsonb: day ("mon" to "sun") to a list of [opens, closes] times in India. */
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, List<List<String>>> hours = Map.of();

    // Without a name here Hibernate would look for a column called is247.
    @Column(name = "is_24x7")
    private boolean is24x7;

    /** jsonb: facts that depend on the type, such as "note" and "source_url". */
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> details = Map.of();

    private boolean verified;

    private Instant verifiedAt;

    private String verifiedBy;

    private String verifyMethod;

    private Long createdBy;

    private Long updatedBy;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    protected Place() {
    }

    Place(Type type, String slug, String name) {
        this.type = type;
        this.slug = slug;
        this.name = name;
    }

    Type getType() {
        return type;
    }

    String getSlug() {
        return slug;
    }

    String getName() {
        return name;
    }

    String getArea() {
        return area;
    }

    String getAddress() {
        return address;
    }

    Double getLatitude() {
        return latitude;
    }

    Double getLongitude() {
        return longitude;
    }

    List<String> getPhones() {
        return List.of(phones);
    }

    String getWhatsapp() {
        return whatsapp;
    }

    String getWebsite() {
        return website;
    }

    Map<String, List<List<String>>> getHours() {
        return hours;
    }

    boolean is24x7() {
        return is24x7;
    }

    Map<String, Object> getDetails() {
        return details;
    }

    boolean isVerified() {
        return verified;
    }

    Instant getVerifiedAt() {
        return verifiedAt;
    }

    Long getId() {
        return id;
    }

    Status getStatus() {
        return status;
    }

    String getCity() {
        return city;
    }

    String getWard() {
        return ward;
    }

    String getVerifiedBy() {
        return verifiedBy;
    }

    String getVerifyMethod() {
        return verifyMethod;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    /** A details value as text, or null when it is missing or blank. */
    String detail(String key) {
        Object value = details.get(key);
        return value == null || value.toString().isBlank() ? null : value.toString();
    }

    /** A details value that is a list, as text items. */
    List<String> detailList(String key) {
        return details.get(key) instanceof List<?> items ? items.stream().map(Object::toString).toList() : List.of();
    }

    void apply(PlaceAdmin.PlaceForm form, long by) {
        if (id == null) {
            createdBy = by;
        }
        type = form.type();
        slug = form.slug();
        name = form.name();
        city = blankToNull(form.city());
        area = blankToNull(form.area());
        ward = blankToNull(form.ward());
        address = blankToNull(form.address());
        latitude = form.latitude();
        longitude = form.longitude();
        phones = form.phones().stream().map(String::strip).filter(p -> !p.isEmpty()).toArray(String[]::new);
        whatsapp = blankToNull(form.whatsapp());
        website = blankToNull(form.website());
        hours = form.hours() == null ? Map.of() : Map.copyOf(form.hours());
        is24x7 = form.is24x7();
        details = filled(form.details());
        updatedBy = by;
    }

    void changeStatus(Status status, long by) {
        this.status = status;
        this.updatedBy = by;
    }

    /** Someone phoned or visited and confirmed the details. */
    void markChecked(String byName, String method, Instant at, long by) {
        verified = true;
        verifiedAt = at;
        verifiedBy = byName;
        verifyMethod = method;
        updatedBy = by;
    }

    void markUnchecked(long by) {
        verified = false;
        verifiedAt = null;
        verifiedBy = null;
        verifyMethod = null;
        updatedBy = by;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** The details the form filled in: empty boxes are left out, so they are not stored as blanks. */
    private static Map<String, Object> filled(Map<String, Object> details) {
        if (details == null) {
            return Map.of();
        }
        Map<String, Object> kept = new java.util.LinkedHashMap<>();
        details.forEach((key, value) -> {
            if (value != null && !(value instanceof String text && text.isBlank())) {
                kept.put(key, value);
            }
        });
        return Map.copyOf(kept);
    }
}
