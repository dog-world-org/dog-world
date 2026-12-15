package org.dogworld.directory;

import java.util.List;
import java.util.Set;

import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Open to everyone. */
@RestController
class ListingController {

    record LegalContacts(String city, List<ListingService.Listing> organisations,
            List<ListingService.Listing> lawyers) {
    }

    record Providers(String city, List<ListingService.Listing> providers) {
    }

    private final ListingService listings;

    ListingController(ListingService listings) {
        this.listings = listings;
    }

    @GetMapping("/api/v1/legal/contacts")
    LegalContacts legal(@RequestParam(defaultValue = "Bengaluru") @Size(max = 60) String city) {
        String where = city.strip();
        return new LegalContacts(where, listings.find(Set.of(Place.Type.LEGAL_AID), where),
                listings.find(Set.of(Place.Type.LAWYER), where));
    }

    /** kind is "grooming" or "home-vet". */
    @GetMapping("/api/v1/providers/{kind}")
    Providers providers(@PathVariable String kind, @RequestParam(defaultValue = "Bengaluru") @Size(max = 60) String city) {
        Place.Type type = switch (kind) {
            case "grooming" -> Place.Type.GROOMER;
            case "home-vet" -> Place.Type.HOME_VET;
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        };
        String where = city.strip();
        return new Providers(where, listings.find(Set.of(type), where));
    }
}
