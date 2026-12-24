package org.dogworld.directory;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.SiteSettings;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Open to everyone. */
@RestController
@Validated
class DirectoryController {

    private final DirectoryService directory;
    private final SiteSettings site;

    DirectoryController(DirectoryService directory, SiteSettings site) {
        this.directory = directory;
        this.site = site;
    }

    /**
     * type: any of HOSPITAL, CLINIC, RESCUE, AMBULANCE, SHELTER, HELPLINE (repeat or comma separate). lat and lng:
     * the visitor's location, used only to sort and never stored.
     */
    @GetMapping("/api/v1/directory")
    List<DirectoryService.Entry> directory(@RequestParam(defaultValue = "") @Size(max = 60) String city,
            @RequestParam(required = false) List<String> type,
            @RequestParam(defaultValue = "false") boolean openNow,
            @RequestParam(defaultValue = "false") boolean only24x7,
            @RequestParam(required = false) @DecimalMin("-90") @DecimalMax("90") Double lat,
            @RequestParam(required = false) @DecimalMin("-180") @DecimalMax("180") Double lng,
            @RequestParam(defaultValue = "") @Size(max = 100) String q) {
        return directory.find(site.knownCity(city), new DirectoryService.Filter(types(type), openNow, only24x7, lat, lng, q));
    }

    @GetMapping("/api/v1/directory/{slug}")
    DirectoryService.EntryPage entry(@PathVariable @Pattern(regexp = "[a-z0-9-]{1,80}") String slug) {
        return directory.entry(slug);
    }

    @GetMapping("/api/v1/feeding-spots")
    List<DirectoryService.FeedingSpot> feedingSpots(@RequestParam(defaultValue = "") @Size(max = 60) String city) {
        return directory.feedingSpots(site.knownCity(city));
    }

    @GetMapping("/api/v1/ngos")
    List<DirectoryService.Ngo> ngos(@RequestParam(defaultValue = "") @Size(max = 60) String city) {
        return directory.ngos(site.knownCity(city));
    }

    private static Set<Place.Type> types(List<String> asked) {
        Set<Place.Type> types = EnumSet.noneOf(Place.Type.class);
        if (asked == null) {
            return types;
        }
        for (String name : asked) {
            for (String one : name.split(",")) {
                try {
                    Place.Type type = Place.Type.valueOf(one.strip().toUpperCase());
                    if (!DirectoryService.DIRECTORY_TYPES.contains(type)) {
                        throw new IllegalArgumentException();
                    }
                    types.add(type);
                } catch (IllegalArgumentException e) {
                    throw ApiProblem.badRequest("type.unknown", "Unknown place type: " + one.strip());
                }
            }
        }
        return types;
    }
}
