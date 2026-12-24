package org.dogworld.admin;

import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.NotNull;

import org.dogworld.accounts.AccountStats;
import org.dogworld.directory.PlaceAdmin;
import org.dogworld.knowledge.KnowledgeAdmin;
import org.dogworld.shared.CurrentUser;
import org.dogworld.shared.SiteSettings;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The admin dashboard and settings. OWNER and ADMIN only (the /api/v1/admin/** rule in SecurityConfig). Each
 * content type has its editor in its own module (places, articles, foods, breeds, shop links, suggestions).
 */
@RestController
@RequestMapping("/api/v1/admin")
class AdminController {

    record Dashboard(long uncheckedPlaces, long openSuggestions, long firstAidWaitingForVet, long users) {
    }

    /** A technical setting as the admin panel shows it. A secret's value is never sent. */
    record TechnicalSetting(String key, String value, boolean encrypted, String description) {
    }

    record SiteSettingChange(@NotNull Map<String, Object> value) {
    }

    private final PlaceAdmin places;
    private final KnowledgeAdmin knowledge;
    private final AccountStats accounts;
    private final SiteSettings site;
    private final JdbcClient database;

    AdminController(PlaceAdmin places, KnowledgeAdmin knowledge, AccountStats accounts, SiteSettings site,
            JdbcClient database) {
        this.places = places;
        this.knowledge = knowledge;
        this.accounts = accounts;
        this.site = site;
        this.database = database;
    }

    @GetMapping("/dashboard")
    Dashboard dashboard() {
        return new Dashboard(places.uncheckedCount(), accounts.openSuggestions(), knowledge.firstAidWaitingForVet(),
                accounts.users());
    }

    @GetMapping("/site-settings")
    Map<String, Map<String, Object>> siteSettings() {
        return site.all();
    }

    @PutMapping("/site-settings/{key}")
    Map<String, Object> changeSiteSetting(@AuthenticationPrincipal Jwt jwt, @PathVariable String key,
            @RequestBody SiteSettingChange body) {
        return site.change(key, body.value(), CurrentUser.id(jwt));
    }

    /**
     * The technical settings (dog_world_properties), to read only: they are changed with the settings tool on
     * the server and need a restart. Secrets show as "(encrypted)" or "(not set)".
     */
    @GetMapping("/settings")
    List<TechnicalSetting> settings() {
        return database.sql("""
                select prop_key, prop_value, encrypted, description from dog_world_properties
                 where deleted_at is null order by prop_key""")
                .query((row, n) -> {
                    boolean encrypted = row.getBoolean("encrypted");
                    String value = row.getString("prop_value");
                    String shown = value == null || value.isBlank() ? "(not set)" : encrypted ? "(encrypted)" : value;
                    return new TechnicalSetting(row.getString("prop_key"), shown, encrypted, row.getString("description"));
                })
                .list();
    }
}
