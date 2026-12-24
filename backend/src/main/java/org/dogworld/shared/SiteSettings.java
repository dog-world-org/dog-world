package org.dogworld.shared;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The site_setting rows (edited in the admin panel) and the few technical settings the browser needs. */
@Service
public class SiteSettings {

    /** What every page may read. Nothing secret. */
    public record PublicSettings(List<String> cities, String defaultCity, String mapTileUrl, String mapAttribution,
            Map<String, Object> homeNotice, Map<String, Object> grievanceOfficer) {
    }

    private final SiteSettingRepository settings;
    private final Revisions revisions;
    private final ContentCache cache;
    private final List<String> cities;
    private final String mapTileUrl;
    private final String mapAttribution;

    SiteSettings(SiteSettingRepository settings, Revisions revisions, ContentCache cache,
            @Value("${dogworld.cities:Bengaluru}") String cities,
            @Value("${dogworld.map.tile-url:https://tile.openstreetmap.org/{z}/{x}/{y}.png}") String mapTileUrl,
            @Value("${dogworld.map.attribution:© OpenStreetMap contributors}") String mapAttribution) {
        this.settings = settings;
        this.revisions = revisions;
        this.cache = cache;
        this.cities = Arrays.stream(cities.split(",")).map(String::strip).filter(c -> !c.isEmpty()).toList();
        this.mapTileUrl = mapTileUrl;
        this.mapAttribution = mapAttribution;
    }

    public List<String> cities() {
        return cities.isEmpty() ? List.of("Bengaluru") : cities;
    }

    /** The city as the site spells it, or the default when it is not one we know. Keeps cache keys few. */
    public String knownCity(String asked) {
        return cities().stream().filter(c -> c.equalsIgnoreCase(asked == null ? "" : asked.strip()))
                .findFirst().orElse(cities().getFirst());
    }

    @Transactional(readOnly = true)
    public PublicSettings forEveryone() {
        return cache.get("site-settings", () -> {
            Map<String, Map<String, Object>> all = all();
            return new PublicSettings(cities(), cities().getFirst(), mapTileUrl, mapAttribution,
                    all.getOrDefault("home.notice", Map.of()), all.getOrDefault("grievance.officer", Map.of()));
        });
    }

    @Transactional(readOnly = true)
    public Map<String, Map<String, Object>> all() {
        Map<String, Map<String, Object>> all = new LinkedHashMap<>();
        settings.findAllByOrderByKey().forEach(s -> all.put(s.getKey(), s.getValue()));
        return all;
    }

    /** Only keys that exist can be changed; a new key needs a migration, like every other setting. */
    @Transactional
    public Map<String, Object> change(String key, Map<String, Object> value, long by) {
        SiteSetting setting = settings.findById(key)
                .orElseThrow(() -> ApiProblem.notFound("setting.unknown", "There is no such setting."));
        setting.change(value, by);
        revisions.record(Revisions.Target.SITE_SETTING, 0, Map.of("key", key, "value", value), by);
        cache.clear();
        return setting.getValue();
    }
}
