package org.dogworld.shop;

import java.time.Instant;
import java.time.LocalDate;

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
import org.hibernate.annotations.UpdateTimestamp;

/** A link to a product in a partner store. Dog World sells nothing itself in Phase 1. */
@Entity
@Table(name = "shop_link")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update shop_link set deleted_at = now() where id = ?")
class ShopLink extends SoftDeletable {

    enum Category {
        FOOD, HEALTH, WALK, HOME, PLAY
    }

    enum Status {
        DRAFT, PUBLISHED, ARCHIVED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Enumerated(EnumType.STRING)
    private Category category;

    private String partner;

    private String url;

    private Long imageMediaId;

    private String priceText = "";

    private String why = "";

    private String tone = "#e5e7eb";

    private int position;

    @Enumerated(EnumType.STRING)
    private Status status = Status.DRAFT;

    private LocalDate lastCheckedAt;

    private Long createdBy;

    private Long updatedBy;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    protected ShopLink() {
    }

    ShopLink(String title, Category category, String partner, String url) {
        this.title = title;
        this.category = category;
        this.partner = partner;
        this.url = url;
    }

    Long getId() {
        return id;
    }

    String getTitle() {
        return title;
    }

    Category getCategory() {
        return category;
    }

    String getPartner() {
        return partner;
    }

    String getUrl() {
        return url;
    }

    Long getImageMediaId() {
        return imageMediaId;
    }

    String getPriceText() {
        return priceText;
    }

    String getWhy() {
        return why;
    }

    String getTone() {
        return tone;
    }

    int getPosition() {
        return position;
    }

    Status getStatus() {
        return status;
    }

    LocalDate getLastCheckedAt() {
        return lastCheckedAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    void apply(ShopAdmin.LinkForm form, long by) {
        if (id == null) {
            createdBy = by;
        }
        title = form.title().strip();
        category = form.category();
        partner = form.partner().strip();
        url = form.url().strip();
        imageMediaId = form.imageMediaId();
        priceText = form.priceText() == null ? "" : form.priceText().strip();
        why = form.why() == null ? "" : form.why().strip();
        tone = form.tone() == null ? "#e5e7eb" : form.tone();
        position = form.position();
        lastCheckedAt = form.lastCheckedAt();
        updatedBy = by;
    }

    void changeStatus(Status status, long by) {
        this.status = status;
        this.updatedBy = by;
    }
}
