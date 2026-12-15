package org.dogworld.directory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Which legal, grooming and home vet listings are shown, and what is shown of each. The database is mocked. */
class ListingServiceTest {

    private final PlaceRepository places = mock();
    private final ListingService service = new ListingService(places);

    @Test
    void aBusinessNobodyCheckedAndWithoutASourceIsHidden() {
        found(business("hidden", Map.of()), business("sourced", Map.of("source_url", "https://example.org")));

        assertThat(names(Place.Type.GROOMER)).containsExactly("sourced");
    }

    @Test
    void aWebAddressThatIsNotHttpIsNotASource() {
        found(business("script", Map.of("source_url", "javascript:alert(1)")));

        assertThat(names(Place.Type.GROOMER)).isEmpty();
    }

    @Test
    void theListIsAlphabeticalWhateverTheCheckedStateOrCapitals() {
        Place checked = business("zebra", Map.of());
        ReflectionTestUtils.setField(checked, "verified", true);
        found(checked, business("apple", Map.of("source_url", "https://a.example")),
                business("Mango", Map.of("source_url", "https://m.example")));

        assertThat(names(Place.Type.GROOMER)).containsExactly("apple", "Mango", "zebra");
    }

    @Test
    void aLawyerIsHiddenWithoutRecordedConsent() {
        found(lawyer("Without consent", Map.of("enrolment_no", "KAR/1/2000")),
                lawyer("With consent", Map.of("enrolment_no", "KAR/2/2001", "consent_given_at", "2026-12-15")));

        assertThat(names(Place.Type.LAWYER)).containsExactly("With consent");
    }

    @Test
    void ofALawyerOnlyNameEnrolmentPracticeAreaAndContactAreShown() {
        Place lawyer = lawyer("A. Lawyer", Map.of("enrolment_no", "KAR/2/2001", "consent_given_at", "2026-12-15",
                "practice_area", "Animal law", "email", "a@example.org", "note", "Top lawyer!",
                "price_note", "Rs 100", "service_areas", List.of("Everywhere"), "source_url", "https://x.example"));
        found(lawyer);

        assertThat(service.find(Set.of(Place.Type.LAWYER), "Bengaluru")).singleElement().satisfies(listing -> {
            assertThat(listing.enrolmentNo()).isEqualTo("KAR/2/2001");
            assertThat(listing.practiceArea()).isEqualTo("Animal law");
            assertThat(listing.email()).isEqualTo("a@example.org");
            assertThat(listing.note()).isNull();
            assertThat(listing.priceNote()).isNull();
            assertThat(listing.serviceAreas()).isEmpty();
            assertThat(listing.sourceUrl()).isNull();
        });
    }

    @Test
    void anyOtherPersonMarkedAsOneNeedsConsentToo() {
        found(business("Person without consent", Map.of("individual", "true", "source_url", "https://x.example")));

        assertThat(names(Place.Type.GROOMER)).isEmpty();
    }

    @Test
    void anEmailThatCouldBreakALinkIsDropped() {
        found(business("a", Map.of("source_url", "https://a.example", "email", "x@y.org\" onclick=\"bad")),
                business("b", Map.of("source_url", "https://b.example", "email", "ok@example.org")));

        assertThat(service.find(Set.of(Place.Type.GROOMER), "Bengaluru")).extracting("email")
                .containsExactly(null, "ok@example.org");
    }

    @Test
    void priceNotesAndServiceAreasAreShownForABusiness() {
        found(business("a", Map.of("source_url", "https://a.example", "price_note", "Rs 999 on 15 Dec 2026",
                "service_areas", List.of("HSR", "Koramangala"))));

        assertThat(service.find(Set.of(Place.Type.GROOMER), "Bengaluru")).singleElement().satisfies(listing -> {
            assertThat(listing.priceNote()).isEqualTo("Rs 999 on 15 Dec 2026");
            assertThat(listing.serviceAreas()).containsExactly("HSR", "Koramangala");
        });
    }

    @Test
    void thePrimaryFlagMarksOneListingWithoutChangingTheAlphabeticalOrder() {
        found(business("Zeta", Map.of("source_url", "https://z.example", "primary", "true")),
                business("Alpha", Map.of("source_url", "https://a.example")));

        assertThat(service.find(Set.of(Place.Type.GROOMER), "Bengaluru"))
                .extracting(ListingService.Listing::name, ListingService.Listing::primary)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("Alpha", false), org.assertj.core.groups.Tuple.tuple("Zeta", true));
    }

    private List<String> names(Place.Type type) {
        return service.find(Set.of(type), "Bengaluru").stream().map(ListingService.Listing::name).toList();
    }

    private void found(Place... found) {
        when(places.findPublished(any(), eq("Bengaluru"), any())).thenReturn(List.of(found));
    }

    private static Place business(String name, Map<String, Object> details) {
        return place(Place.Type.GROOMER, name, details);
    }

    private static Place lawyer(String name, Map<String, Object> details) {
        return place(Place.Type.LAWYER, name, details);
    }

    private static Place place(Place.Type type, String name, Map<String, Object> details) {
        Place place = new Place(type, name.toLowerCase().replace(' ', '-'), name);
        ReflectionTestUtils.setField(place, "details", details);
        return place;
    }
}
