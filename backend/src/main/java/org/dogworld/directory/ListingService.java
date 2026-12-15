package org.dogworld.directory;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Legal aid, lawyers, home groomers and home vets. The list is neutral: alphabetical, with no ranking,
 * rating or paid place. A business is shown when someone has checked it, or when it names its source (then it
 * is marked "not yet checked"). A person is shown only with the consent we recorded when they were added.
 */
@Service
@Transactional(readOnly = true)
class ListingService {

    private static final Limit MOST = Limit.of(200);
    private static final Pattern EMAIL = Pattern.compile("[^\\s@<>\"]+@[^\\s@<>\"]+");

    /** primary: the one contact the page puts first in colour (details.primary = "true"); it never changes the A to Z order. */
    record Listing(String slug, String type, String name, String area, String address, List<String> phones,
            String whatsapp, String email, String website, String note, String priceNote, List<String> serviceAreas,
            String practiceArea, String enrolmentNo, boolean verified, Instant verifiedAt, String sourceUrl,
            String sourceDate, boolean primary) {
    }

    private final PlaceRepository places;

    ListingService(PlaceRepository places) {
        this.places = places;
    }

    List<Listing> find(Set<Place.Type> types, String city) {
        return places.findPublished(types, city, MOST).stream()
                .filter(ListingService::mayBeShown)
                .map(ListingService::listing)
                .sorted(Comparator.comparing(Listing::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private static boolean isPerson(Place place) {
        return place.getType() == Place.Type.LAWYER || "true".equals(text(place, "individual"));
    }

    private static boolean mayBeShown(Place place) {
        if (isPerson(place)) {
            return text(place, "consent_given_at") != null;
        }
        return place.isVerified() || webAddress(text(place, "source_url")) != null;
    }

    private static Listing listing(Place place) {
        boolean person = isPerson(place);
        // Of a person, only the name, enrolment number, practice area and ways to get in touch.
        return new Listing(place.getSlug(), place.getType().name(), place.getName(), place.getArea(),
                place.getAddress(), place.getPhones(), place.getWhatsapp(), email(text(place, "email")),
                webAddress(place.getWebsite()), person ? null : text(place, "note"),
                person ? null : text(place, "price_note"), person ? List.of() : list(place, "service_areas"),
                text(place, "practice_area"), text(place, "enrolment_no"), place.isVerified(),
                place.getVerifiedAt(), person ? null : webAddress(text(place, "source_url")),
                person ? null : text(place, "source_date"), "true".equals(text(place, "primary")));
    }

    private static String text(Place place, String key) {
        Object value = place.getDetails().get(key);
        return value == null || value.toString().isBlank() ? null : value.toString();
    }

    private static List<String> list(Place place, String key) {
        return place.getDetails().get(key) instanceof List<?> items ? items.stream().map(Object::toString).toList()
                : List.of();
    }

    /** A mailto: link is built from this, so anything that does not look like one address is dropped. */
    private static String email(String value) {
        return value != null && EMAIL.matcher(value).matches() ? value : null;
    }

    /** Only http and https links are passed on: anything else could run a script when clicked. */
    private static String webAddress(String value) {
        return value != null && (value.startsWith("https://") || value.startsWith("http://")) ? value : null;
    }
}
