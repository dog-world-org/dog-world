package org.dogworld.healthcard;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

/**
 * A row of the dog table. In Phase 1 only OWNED dogs (Health Cards) are read or written by the app; RESCUE rows
 * and their placements are never touched here.
 */
@Entity
@Table(name = "dog")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update dog set deleted_at = now() where id = ?")
class Dog extends SoftDeletable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String kind = "OWNED";

    private Long ownerUserId;

    private String name;

    private Long photoMediaId;

    private String breed = "";

    private String breedSlug;

    private String sex;

    private LocalDate birthDate;

    private boolean birthDateIsApprox;

    private boolean sterilised;

    private String microchip;

    private String colour = "";

    private String city;

    /** jsonb, snake_case keys; read and written through {@link HealthCard.Health}. */
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> health = Map.of();

    private LocalDate nextDueDate;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    protected Dog() {
    }

    Dog(long ownerUserId, String name) {
        this.ownerUserId = ownerUserId;
        this.name = name;
    }

    Long getId() {
        return id;
    }

    Long getOwnerUserId() {
        return ownerUserId;
    }

    String getName() {
        return name;
    }

    Long getPhotoMediaId() {
        return photoMediaId;
    }

    String getBreed() {
        return breed;
    }

    String getBreedSlug() {
        return breedSlug;
    }

    String getSex() {
        return sex;
    }

    LocalDate getBirthDate() {
        return birthDate;
    }

    boolean isBirthDateIsApprox() {
        return birthDateIsApprox;
    }

    boolean isSterilised() {
        return sterilised;
    }

    String getMicrochip() {
        return microchip;
    }

    String getColour() {
        return colour;
    }

    String getCity() {
        return city;
    }

    Map<String, Object> getHealth() {
        return health;
    }

    LocalDate getNextDueDate() {
        return nextDueDate;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    void change(HealthCard.DogForm form, Map<String, Object> health, LocalDate nextDueDate) {
        this.name = form.name().strip();
        this.breed = form.breed() == null ? "" : form.breed().strip();
        this.breedSlug = form.breedSlug();
        this.sex = form.sex();
        this.birthDate = form.birthDate();
        this.birthDateIsApprox = form.birthDateIsApprox();
        this.sterilised = form.sterilised();
        this.microchip = form.microchip() == null || form.microchip().isBlank() ? null : form.microchip().strip();
        this.colour = form.colour() == null ? "" : form.colour().strip();
        this.city = form.city();
        this.health = health;
        this.nextDueDate = nextDueDate;
    }

    void changePhoto(Long mediaId) {
        this.photoMediaId = mediaId;
    }

    /** DPDP erasure: the row stays (soft delete) but nothing personal is left in it. */
    void erase(Long by, Instant now) {
        name = "Deleted";
        breed = "";
        microchip = null;
        colour = "";
        city = null;
        photoMediaId = null;
        health = Map.of();
        nextDueDate = null;
        markDeleted(by, now);
    }

}
