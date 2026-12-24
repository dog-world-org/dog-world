package org.dogworld.shared;

import java.time.Instant;
import java.util.Map;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/** Content the admin edits that is not a list, such as the home page notice. */
@Entity
@Table(name = "site_setting")
@SQLRestriction("deleted_at is null")
@SQLDelete(sql = "update site_setting set deleted_at = now() where key = ?")
class SiteSetting extends SoftDeletable {

    @Id
    private String key;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> value;

    @UpdateTimestamp
    private Instant updatedAt;

    private Long updatedBy;

    protected SiteSetting() {
    }

    SiteSetting(String key, Map<String, Object> value) {
        this.key = key;
        this.value = value;
    }

    String getKey() {
        return key;
    }

    Map<String, Object> getValue() {
        return value;
    }

    void change(Map<String, Object> value, Long by) {
        this.value = value;
        this.updatedBy = by;
    }
}
