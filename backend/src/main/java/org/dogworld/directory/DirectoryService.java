package org.dogworld.directory;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.ContentCache;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The directory (vets, rescue groups, ambulances, shelters, helplines), feeding spots and the NGOs people can
 * give to. Like Emergency, a place is shown only when someone checked it or when it names where its details came
 * from; the second kind is marked "not yet checked". Lists are read once and kept in memory (ContentCache), so
 * filtering and "nearest first" cost no database work.
 */
@Service
@Transactional(readOnly = true)
class DirectoryService {

    static final Set<Place.Type> DIRECTORY_TYPES = Set.of(Place.Type.HOSPITAL, Place.Type.CLINIC, Place.Type.RESCUE,
            Place.Type.AMBULANCE, Place.Type.SHELTER, Place.Type.HELPLINE);
    private static final Set<Place.Type> GIVING_TYPES = Set.of(Place.Type.NGO, Place.Type.RESCUE, Place.Type.SHELTER);
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final Limit MOST = Limit.of(2000);

    record Entry(String slug, String type, String name, String area, String address, Double latitude,
            Double longitude, boolean locationApprox, List<String> phones, String whatsapp, String website,
            Map<String, List<List<String>>> hours, boolean is24x7, Boolean openNow, String note, boolean verified,
            Instant verifiedAt, String sourceUrl, String sourceDate, Double distanceKm) {
    }

    record EntryPage(Entry entry, String city, String ward, String email, List<String> services, String verifiedBy,
            String verifyMethod) {
    }

    record Filter(Set<Place.Type> types, boolean openNow, boolean only24x7, Double lat, Double lng, String query) {
    }

    record FeedingSpot(String slug, String name, String ward, String area, String landmark, String times,
            String approvedBy, String sourceUrl, String sourceDate, Double latitude, Double longitude) {
    }

    record Ngo(String slug, String name, String area, List<String> does, String about, String website,
            List<String> phones, String whatsapp, String donateUrl, String upi, boolean fcra, boolean verified,
            String sourceUrl) {
    }

    private final PlaceRepository places;
    private final ContentCache cache;
    private final Clock clock;

    DirectoryService(PlaceRepository places, ContentCache cache, Clock clock) {
        this.places = places;
        this.cache = cache;
        this.clock = clock;
    }

    /** Checked first, then open now, then 24x7, then by name; with a location, nearest first instead. */
    List<Entry> find(String city, Filter filter) {
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), INDIA);
        String words = filter.query() == null ? "" : filter.query().strip().toLowerCase(Locale.ROOT);
        Comparator<Entry> order = filter.lat() != null && filter.lng() != null
                ? Comparator.comparing(Entry::distanceKm, Comparator.nullsLast(Comparator.naturalOrder()))
                : Comparator.comparing((Entry e) -> !e.verified())
                        .thenComparing(e -> !Boolean.TRUE.equals(e.openNow()))
                        .thenComparing(e -> !e.is24x7())
                        .thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER);
        return published(city, DIRECTORY_TYPES).stream()
                .filter(p -> filter.types().isEmpty() || filter.types().contains(p.getType()))
                .filter(p -> !filter.only24x7() || p.is24x7())
                .filter(p -> words.isEmpty() || matches(p, words))
                .map(p -> entry(p, now, filter.lat(), filter.lng()))
                .filter(e -> !filter.openNow() || Boolean.TRUE.equals(e.openNow()))
                .sorted(order)
                .toList();
    }

    EntryPage entry(String slug) {
        Place place = places.findPublishedBySlug(slug)
                .filter(p -> DIRECTORY_TYPES.contains(p.getType()) && mayBeShown(p))
                .orElseThrow(() -> ApiProblem.notFound("place.unknown", "There is no such place in the directory."));
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), INDIA);
        return new EntryPage(entry(place, now, null, null), place.getCity(), place.getWard(),
                email(place.detail("email")), place.detailList("services"), place.getVerifiedBy(),
                place.getVerifyMethod());
    }

    /**
     * Only spots an official body approved (GBA in Bengaluru). A spot without the approving body and its source
     * is never shown: feeding at an unapproved spot can put a feeder at legal risk.
     */
    List<FeedingSpot> feedingSpots(String city) {
        return cache.get("feeding-spots:" + city, () -> places.findPublished(Set.of(Place.Type.FEEDING_SPOT), city, MOST)
                .stream()
                .filter(p -> p.detail("approving_body") != null && webAddress(p.detail("source_url")) != null)
                .map(p -> new FeedingSpot(p.getSlug(), p.getName(), p.getWard(), p.getArea(), p.getAddress(),
                        p.detail("times"), p.detail("approving_body"), webAddress(p.detail("source_url")),
                        p.detail("source_date"), p.getLatitude(), p.getLongitude()))
                .sorted(Comparator.comparing((FeedingSpot s) -> s.ward() == null ? "" : s.ward())
                        .thenComparing(FeedingSpot::name))
                .toList());
    }

    /** Organisations with their own donation page. Dog World never handles the money. A to Z, never ranked. */
    List<Ngo> ngos(String city) {
        return cache.get("ngos:" + city, () -> places.findPublished(GIVING_TYPES, city, MOST).stream()
                .filter(this::mayBeShown)
                // Rishi, 2026-12-24: until donation pages are known, list rescue groups people can contact.
                .filter(p -> p.getType() == Place.Type.NGO || webAddress(p.detail("donation_url")) != null
                        || !p.getPhones().isEmpty() || webAddress(p.getWebsite()) != null)
                .map(p -> new Ngo(p.getSlug(), p.getName(), p.getArea(), p.detailList("does"), p.detail("note"),
                        webAddress(p.getWebsite()), p.getPhones(), p.getWhatsapp(), webAddress(p.detail("donation_url")),
                        upi(p.detail("upi_id")),
                        "true".equals(p.detail("fcra_registered")), p.isVerified(), webAddress(p.detail("source_url"))))
                .sorted(Comparator.comparing(Ngo::name, String.CASE_INSENSITIVE_ORDER))
                .toList());
    }

    private List<Place> published(String city, Set<Place.Type> types) {
        return cache.get("directory:" + city, () -> places.findPublished(types, city, MOST).stream()
                .filter(this::mayBeShown)
                .toList());
    }

    private boolean mayBeShown(Place place) {
        return place.isVerified() || webAddress(place.detail("source_url")) != null;
    }

    private static boolean matches(Place place, String words) {
        String text = (place.getName() + " " + nullToEmpty(place.getArea()) + " " + nullToEmpty(place.detail("note")))
                .toLowerCase(Locale.ROOT);
        for (String word : words.split("\\s+")) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private static Entry entry(Place place, LocalDateTime now, Double lat, Double lng) {
        Boolean openNow = place.is24x7() ? Boolean.TRUE : OpeningHours.isOpen(place.getHours(), now);
        Double distance = lat != null && lng != null && place.getLatitude() != null && place.getLongitude() != null
                ? Math.round(distanceKm(lat, lng, place.getLatitude(), place.getLongitude()) * 10) / 10.0
                : null;
        return new Entry(place.getSlug(), place.getType().name(), place.getName(), place.getArea(),
                place.getAddress(), place.getLatitude(), place.getLongitude(),
                "true".equals(place.detail("location_approx")), place.getPhones(), place.getWhatsapp(),
                webAddress(place.getWebsite()), place.getHours(), place.is24x7(), openNow, place.detail("note"),
                place.isVerified(), place.getVerifiedAt(), webAddress(place.detail("source_url")),
                place.detail("source_date"), distance);
    }

    /** Straight-line (great circle) distance in kilometres. */
    static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return 6371 * 2 * Math.asin(Math.sqrt(a));
    }

    /** Only http and https links are passed on: anything else could run a script when clicked. */
    static String webAddress(String value) {
        return value != null && (value.startsWith("https://") || value.startsWith("http://")) ? value : null;
    }

    private static String email(String value) {
        return value != null && value.matches("[^\\s@<>\"]+@[^\\s@<>\"]+") ? value : null;
    }

    /** A UPI id looks like name@bank; anything else is dropped so a payment link is never built from junk. */
    private static String upi(String value) {
        return value != null && value.matches("[A-Za-z0-9._-]{2,64}@[A-Za-z]{2,32}") ? value : null;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
