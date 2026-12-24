package org.dogworld.shared;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Open to everyone: cities, map tiles and notices the pages need. */
@RestController
class PublicSettingsController {

    private final SiteSettings settings;

    PublicSettingsController(SiteSettings settings) {
        this.settings = settings;
    }

    @GetMapping("/api/v1/settings/public")
    SiteSettings.PublicSettings publicSettings() {
        return settings.forEveryone();
    }
}
