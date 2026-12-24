package org.dogworld.directory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.ContentCache;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DirectoryServiceTest {

    // Monday 10:00 in India.
    private static final Clock MONDAY_MORNING = Clock.fixed(Instant.parse("2026-12-14T04:30:00Z"), ZoneOffset.UTC);
    private static final String SOURCE = "https://example.org/list";

    private final PlaceRepository places = mock();
    private final DirectoryService service = new DirectoryService(places,
            new ContentCache(Duration.ofMinutes(10), MONDAY_MORNING), MONDAY_MORNING);

    private static DirectoryService.Filter all() {
        return new DirectoryService.Filter(Set.of(), false, false, null, null, "");
    }

    @Test
    void aPlaceNobodyCheckedAndWithoutASourceIsNeverShown() {
        Place noSource = place("mystery", Place.Type.HOSPITAL, Map.of());
        Place withSource = place("cessna", Place.Type.HOSPITAL, Map.of("source_url", SOURCE));
        Place badSource = place("bad", Place.Type.HOSPITAL, Map.of("source_url", "javascript:alert(1)"));
        returns(noSource, withSource, badSource);

        assertThat(service.find("Bengaluru", all())).extracting(DirectoryService.Entry::slug).containsExactly("cessna");
    }

    @Test
    void checkedPlacesComeFirstThenOpenNowThen24x7() {
        Place closed = place("a-closed", Place.Type.CLINIC, Map.of("source_url", SOURCE));
        ReflectionTestUtils.setField(closed, "hours", Map.of("mon", List.of(List.of("18:00", "20:00"))));
        Place open = place("b-open", Place.Type.CLINIC, Map.of("source_url", SOURCE));
        ReflectionTestUtils.setField(open, "hours", Map.of("mon", List.of(List.of("09:00", "17:00"))));
        Place checked = place("c-checked", Place.Type.CLINIC, Map.of());
        ReflectionTestUtils.setField(checked, "verified", true);
        returns(closed, open, checked);

        assertThat(service.find("Bengaluru", all())).extracting(DirectoryService.Entry::slug)
                .containsExactly("c-checked", "b-open", "a-closed");
    }

    @Test
    void openNowAnd24x7AndTypeFiltersKeepOnlyMatchingPlaces() {
        Place allDay = place("all-day", Place.Type.HOSPITAL, Map.of("source_url", SOURCE));
        ReflectionTestUtils.setField(allDay, "is24x7", true);
        Place unknownHours = place("unknown", Place.Type.HOSPITAL, Map.of("source_url", SOURCE));
        Place helpline = place("helpline", Place.Type.HELPLINE, Map.of("source_url", SOURCE));
        returns(allDay, unknownHours, helpline);

        assertThat(service.find("Bengaluru", new DirectoryService.Filter(Set.of(), true, false, null, null, "")))
                .extracting(DirectoryService.Entry::slug).containsExactly("all-day");
        assertThat(service.find("Bengaluru", new DirectoryService.Filter(Set.of(), false, true, null, null, "")))
                .extracting(DirectoryService.Entry::slug).containsExactly("all-day");
        assertThat(service.find("Bengaluru", new DirectoryService.Filter(Set.of(Place.Type.HELPLINE), false, false, null, null, "")))
                .extracting(DirectoryService.Entry::slug).containsExactly("helpline");
    }

    @Test
    void withALocationTheNearestComesFirstAndPlacesWithoutCoordinatesLast() {
        Place far = located("far", 13.10, 77.60);
        Place near = located("near", 12.975, 77.605);
        Place nowhere = place("nowhere", Place.Type.CLINIC, Map.of("source_url", SOURCE));
        returns(far, nowhere, near);

        var found = service.find("Bengaluru", new DirectoryService.Filter(Set.of(), false, false, 12.97, 77.60, ""));

        assertThat(found).extracting(DirectoryService.Entry::slug).containsExactly("near", "far", "nowhere");
        assertThat(found.getFirst().distanceKm()).isLessThan(1.0);
        assertThat(found.getLast().distanceKm()).isNull();
    }

    @Test
    void searchWordsMustAllMatchNameAreaOrNote() {
        Place cupa = place("cupa", Place.Type.RESCUE, Map.of("source_url", SOURCE, "note", "Trauma and rescue"));
        ReflectionTestUtils.setField(cupa, "area", "Hebbal");
        Place other = place("other", Place.Type.RESCUE, Map.of("source_url", SOURCE));
        returns(cupa, other);

        assertThat(service.find("Bengaluru", new DirectoryService.Filter(Set.of(), false, false, null, null, "hebbal TRAUMA")))
                .extracting(DirectoryService.Entry::slug).containsExactly("cupa");
    }

    @Test
    void anApproximateLocationIsFlaggedForThePage() {
        Place place = located("approx", 12.9, 77.6);
        ReflectionTestUtils.setField(place, "details", Map.of("source_url", SOURCE, "location_approx", "true"));
        returns(place);

        assertThat(service.find("Bengaluru", all()).getFirst().locationApprox()).isTrue();
    }

    @Test
    void anEntryOutsideTheDirectoryTypesIs404() {
        Place lawyer = place("someone", Place.Type.LAWYER, Map.of("source_url", SOURCE));
        when(places.findPublishedBySlug("someone")).thenReturn(Optional.of(lawyer));

        assertThatThrownBy(() -> service.entry("someone"))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("place.unknown"));
    }

    @Test
    void feedingSpotsNeedTheApprovingBodyAndItsSource() {
        Place approved = place("ward-12", Place.Type.FEEDING_SPOT,
                Map.of("approving_body", "GBA", "source_url", SOURCE, "times", "6-8 am"));
        Place unofficial = place("corner", Place.Type.FEEDING_SPOT, Map.of("source_url", SOURCE));
        Place noSource = place("park", Place.Type.FEEDING_SPOT, Map.of("approving_body", "GBA"));
        when(places.findPublished(eq(Set.of(Place.Type.FEEDING_SPOT)), eq("Bengaluru"), any()))
                .thenReturn(List.of(approved, unofficial, noSource));

        assertThat(service.feedingSpots("Bengaluru")).singleElement().satisfies(spot -> {
            assertThat(spot.slug()).isEqualTo("ward-12");
            assertThat(spot.approvedBy()).isEqualTo("GBA");
            assertThat(spot.times()).isEqualTo("6-8 am");
        });
    }

    @Test
    void givingListsDonationPagesAndRescueGroupsWithAContactButNotGroupsNobodyCanReach() {
        Map<String, Object> cupaDetails = new HashMap<>(Map.of("source_url", SOURCE,
                "donation_url", "https://cupa.example/donate", "upi_id", "javascript:x"));
        Place cupa = place("cupa", Place.Type.RESCUE, cupaDetails);
        Place noContact = place("unreachable", Place.Type.RESCUE, Map.of("source_url", SOURCE));
        Place rescue = place("rescue", Place.Type.RESCUE, Map.of("source_url", SOURCE));
        ReflectionTestUtils.setField(rescue, "phones", new String[] {"+91 98450 00000"});
        Place ngo = place("ngo", Place.Type.NGO, Map.of("source_url", SOURCE, "upi_id", "dogs.help@okbank",
                "fcra_registered", "true"));
        when(places.findPublished(any(), eq("Bengaluru"), any())).thenReturn(List.of(cupa, noContact, rescue, ngo));

        var ngos = service.ngos("Bengaluru");

        assertThat(ngos).extracting(DirectoryService.Ngo::slug).containsExactly("cupa", "ngo", "rescue");
        var contactOnly = ngos.getLast();
        assertThat(contactOnly.donateUrl()).isNull();
        assertThat(contactOnly.phones()).containsExactly("+91 98450 00000");
        assertThat(contactOnly.verified()).isFalse();
        assertThat(ngos.getFirst().upi()).isNull();
        assertThat(ngos.get(1).upi()).isEqualTo("dogs.help@okbank");
        assertThat(ngos.get(1).fcra()).isTrue();
    }

    @Test
    void distanceBetweenTwoPointsInBengaluruIsRight() {
        // MG Road to Hebbal is about 7 km in a straight line.
        assertThat(DirectoryService.distanceKm(12.9757, 77.6063, 13.0358, 77.5970)).isBetween(6.5, 7.2);
    }

    private void returns(Place... found) {
        when(places.findPublished(eq(DirectoryService.DIRECTORY_TYPES), eq("Bengaluru"), any())).thenReturn(List.of(found));
    }

    private static Place located(String slug, double lat, double lng) {
        Place place = place(slug, Place.Type.CLINIC, Map.of("source_url", SOURCE));
        ReflectionTestUtils.setField(place, "latitude", lat);
        ReflectionTestUtils.setField(place, "longitude", lng);
        return place;
    }

    private static Place place(String slug, Place.Type type, Map<String, Object> details) {
        Place place = new Place(type, slug, slug);
        ReflectionTestUtils.setField(place, "details", details);
        return place;
    }
}
