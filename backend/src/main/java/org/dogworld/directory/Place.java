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
}
