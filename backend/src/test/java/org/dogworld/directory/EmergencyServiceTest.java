package org.dogworld.directory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Which places are shown, in which order. The database is mocked. */
class EmergencyServiceTest {

    // Monday 14 December 2026, 10:00 in India (04:30 UTC).
    private static final Clock MONDAY_MORNING = Clock.fixed(Instant.parse("2026-12-14T04:30:00Z"), ZoneOffset.UTC);

    private final PlaceRepository places = mock();

    @Test
    void anUncheckedPlaceThatNamesNoSourceIsHidden() {
        Place unchecked = place(Place.Type.HOSPITAL, "unchecked", false);
        Place script = place(Place.Type.HOSPITAL, "script", false);
        set(script, "details", Map.of("source_url", "javascript:alert(1)"));
        hospitals(unchecked, script, place(Place.Type.HOSPITAL, "checked", true));

        assertThat(service().find("Bengaluru").hospitals()).extracting("name").containsExactly("checked");
    }

    @Test
    void anUncheckedPlaceWithASourceIsShownAndStaysMarked() {
        Place sourced = place(Place.Type.HOSPITAL, "sourced", false);
        set(sourced, "details", Map.of("source_url", "https://example.gov/help", "note", "For animals"));
        hospitals(sourced);

        assertThat(service().find("Bengaluru").hospitals()).singleElement().satisfies(entry -> {
            assertThat(entry.verified()).isFalse();
            assertThat(entry.sourceUrl()).isEqualTo("https://example.gov/help");
            assertThat(entry.note()).isEqualTo("For animals");
        });
    }

    @Test
    void checkedPlacesComeBeforeUncheckedOnes() {
        Place unchecked = place(Place.Type.HOSPITAL, "A unchecked but open", false);
        set(unchecked, "details", Map.of("source_url", "https://example.org"));
        set(unchecked, "is24x7", true);
        hospitals(unchecked, place(Place.Type.HOSPITAL, "B checked", true));

        assertThat(service().find("Bengaluru").hospitals()).extracting("name")
                .containsExactly("B checked", "A unchecked but open");
    }

    @Test
    void openPlacesComeFirstThenByName() {
        Place closed = place(Place.Type.CLINIC, "A closed", true);
        set(closed, "hours", Map.of("mon", List.of(List.of("17:00", "21:00"))));
        Place unknown = place(Place.Type.CLINIC, "B unknown", true);
        Place open = place(Place.Type.CLINIC, "C open in India now", true);
        set(open, "hours", Map.of("mon", List.of(List.of("09:00", "11:00"))));
        Place always = place(Place.Type.HOSPITAL, "D always", true);
        set(always, "is24x7", true);
        hospitals(closed, unknown, open, always);

        var entries = service().find("Bengaluru").hospitals();

        assertThat(entries).extracting("name")
                .containsExactly("D always", "C open in India now", "A closed", "B unknown");
        assertThat(entries).extracting("openNow").containsExactly(true, true, false, null);
    }

    @Test
    void aWebsiteThatIsNotAWebAddressIsDropped() {
        Place place = place(Place.Type.HOSPITAL, "h", true);
        set(place, "website", "javascript:alert(1)");
        hospitals(place);

        assertThat(service().find("Bengaluru").hospitals().getFirst().website()).isNull();
    }

    private EmergencyService service() {
        return new EmergencyService(places, MONDAY_MORNING);
    }

    private void hospitals(Place... found) {
        returns(Place.Type.HOSPITAL, found);
    }

    private void returns(Place.Type type, Place... found) {
        when(places.findPublished(argThat(types -> types != null && types.contains(type)), eq("Bengaluru"), any()))
                .thenReturn(List.of(found));
    }

    private static Place place(Place.Type type, String name, boolean verified) {
        Place place = new Place(type, name.replace(' ', '-'), name);
        set(place, "verified", verified);
        return place;
    }

    private static void set(Place place, String field, Object value) {
        ReflectionTestUtils.setField(place, field, value);
    }
}
