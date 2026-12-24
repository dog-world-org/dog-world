package org.dogworld.shared;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

/** An uploaded picture. The row says what it is; the file itself is on disk under storageKey. */
@Entity
@Table(name = "media_file")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update media_file set deleted_at = now() where id = ?")
class MediaFile extends SoftDeletable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String storageKey;
    private String mime;
    private int sizeBytes;
    private Integer width;
    private Integer height;
    private Long uploaderId;
    private String visibility = "PRIVATE";

    @CreationTimestamp
    private Instant createdAt;

    protected MediaFile() {
    }

    MediaFile(String storageKey, String mime, int sizeBytes, int width, int height, long uploaderId,
            boolean visibleToAll) {
        this.visibility = visibleToAll ? "PUBLIC" : "PRIVATE";
        this.storageKey = storageKey;
        this.mime = mime;
        this.sizeBytes = sizeBytes;
        this.width = width;
        this.height = height;
        this.uploaderId = uploaderId;
    }

    Long getId() {
        return id;
    }

    String getStorageKey() {
        return storageKey;
    }

    String getMime() {
        return mime;
    }

    boolean isPublic() {
        return "PUBLIC".equals(visibility);
    }

    Long getUploaderId() {
        return uploaderId;
    }
}
