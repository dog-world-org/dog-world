package org.dogworld.directory;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What to show someone with a dog in trouble. A wrong phone number can cost a life, so a place is shown only
 * when someone has checked it, or when it names where its number came from. The second kind is marked "not
 * yet checked" on the page.
 */
@Service
@Transactional(readOnly = true)
class EmergencyService {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final Limit MOST = Limit.of(100);

    record Entry(String slug, String type, String name, String area, String address, Double latitude,
            Double longitude, List<String> phones, String whatsapp, String website, boolean is24x7,
            Boolean openNow, boolean verified, Instant verifiedAt, String note, String sourceUrl) {
    }

    record Emergency(String city, List<Entry> hospitals, List<Entry> rescue, List<Entry> helplines) {
    }

    private final PlaceRepository places;
    private final Clock clock;

    EmergencyService(PlaceRepository places, Clock clock) {
        this.places = places;
        this.clock = clock;
    }

    Emergency find(String city) {
        return new Emergency(city,
                entries(city, Set.of(Place.Type.HOSPITAL, Place.Type.CLINIC)),
                entries(city, Set.of(Place.Type.RESCUE, Place.Type.AMBULANCE, Place.Type.SHELTER)),
                entries(city, Set.of(Place.Type.HELPLINE)));
    }

    /** Checked places first, then open ones, then round-the-clock ones, then by name. */
    private List<Entry> entries(String city, Set<Place.Type> types) {
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), INDIA);
        return places.findPublished(types, city, MOST).stream()
                .filter(this::mayBeShown)
                .map(place -> entry(place, now))
                .sorted(Comparator.comparing((Entry e) -> !e.verified())
                        .thenComparing(e -> !Boolean.TRUE.equals(e.openNow()))
                        .thenComparing(e -> !e.is24x7())
                        .thenComparing(Entry::name))
                .toList();
    }

    private boolean mayBeShown(Place place) {
        return place.isVerified() || webAddress(place.getDetails().get("source_url")) != null;
    }

    private static Entry entry(Place place, LocalDateTime now) {
        Boolean openNow = place.is24x7() ? Boolean.TRUE : OpeningHours.isOpen(place.getHours(), now);
        Object note = place.getDetails().get("note");
        return new Entry(place.getSlug(), place.getType().name(), place.getName(), place.getArea(),
                place.getAddress(), place.getLatitude(), place.getLongitude(), place.getPhones(),
                place.getWhatsapp(), webAddress(place.getWebsite()), place.is24x7(), openNow, place.isVerified(),
                place.getVerifiedAt(), note == null ? null : note.toString(),
                webAddress(place.getDetails().get("source_url")));
    }

    /** Only http and https links are passed on: anything else could run a script when clicked. */
    private static String webAddress(Object value) {
        String text = value == null ? "" : value.toString();
        return text.startsWith("https://") || text.startsWith("http://") ? text : null;
    }
}
