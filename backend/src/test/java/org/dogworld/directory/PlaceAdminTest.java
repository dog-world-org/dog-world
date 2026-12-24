package org.dogworld.directory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.dogworld.shared.ContentCache;
import org.dogworld.shared.Revisions;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PlaceAdminTest {

    private final PlaceRepository places = mock();
    private final Revisions revisions = mock();
    private final ContentCache cache = mock();
    private final PlaceAdmin admin = new PlaceAdmin(places, revisions, cache,
            Clock.fixed(Instant.parse("2026-12-24T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void aFormThatLeavesSomeDetailsEmptyIsSavedWithOnlyTheFilledOnes() {
        when(places.saveAndFlush(any())).thenAnswer(call -> {
            Place place = call.getArgument(0);
            ReflectionTestUtils.setField(place, "id", 12L);
            return place;
        });
        Map<String, Object> details = new HashMap<>();
        details.put("approving_body", "GBA");
        details.put("times", "7 am and 7 pm");
        details.put("note", null);
        details.put("landmark", " ");
        details.put("location_approx", "false");
        var form = new PlaceAdmin.PlaceForm(Place.Type.FEEDING_SPOT, "ward-150", "Ward 150 feeding point",
                "Bengaluru", null, "Ward 150", null, 12.97, 77.59, List.of(), null, null, Map.of(), false, details);

        var saved = admin.save(null, form, 3L);

        assertThat(saved.form().details()).isEqualTo(
                Map.of("approving_body", "GBA", "times", "7 am and 7 pm", "location_approx", "false"));
        assertThat(saved.status()).isEqualTo("DRAFT");
        verify(revisions).record(eq(Revisions.Target.PLACE), eq(12L), any(), eq(3L));
        verify(cache).clear();
    }
}
