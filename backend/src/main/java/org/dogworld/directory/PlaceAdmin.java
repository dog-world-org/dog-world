package org.dogworld.directory;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.ContentCache;
import org.dogworld.shared.PageOf;
import org.dogworld.shared.Revisions;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Places in the admin panel: every type (directory, NGOs, feeding spots, legal aid, lawyers, home vets,
 * groomers). Adding, editing, publishing, marking as checked after a phone call, and deleting (soft).
 */
@Service
@Transactional
public class PlaceAdmin {

    public record Row(long id, String type, String slug, String name, String area, String city, String status,
            boolean verified, Instant verifiedAt, Instant updatedAt) {
    }

    public record PlaceForm(
            @NotNull Place.Type type,
            @NotBlank @Size(max = 80) @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*") String slug,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 60) String city,
            @Size(max = 120) String area,
            @Size(max = 120) String ward,
            @Size(max = 400) String address,
            @DecimalMin("-90") @DecimalMax("90") Double latitude,
            @DecimalMin("-180") @DecimalMax("180") Double longitude,
            @NotNull @Size(max = 6) List<@Pattern(regexp = "[0-9 +()-]{3,20}") String> phones,
            @Pattern(regexp = "[0-9 +()-]{3,20}") String whatsapp,
            @Size(max = 300) @Pattern(regexp = "https?://\\S+") String website,
            Map<String, List<List<@Pattern(regexp = "([01][0-9]|2[0-4]):[0-5][0-9]") String>>> hours,
            boolean is24x7,
            Map<String, Object> details) {
    }

    public record Saved(long id, String status, boolean verified, Instant verifiedAt, String verifiedBy,
            String verifyMethod, PlaceForm form) {
    }

    public record Check(@NotBlank @Size(max = 80) String checkedBy,
            @NotBlank @Pattern(regexp = "PHONE|VISIT|EMAIL|OFFICIAL_LIST|WEBSITE") String method) {
    }

    private final PlaceRepository places;
    private final Revisions revisions;
    private final ContentCache cache;
    private final Clock clock;

    PlaceAdmin(PlaceRepository places, Revisions revisions, ContentCache cache, Clock clock) {
        this.places = places;
        this.revisions = revisions;
        this.cache = cache;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageOf<Row> list(List<Place.Type> types, String query, boolean uncheckedOnly, int page, int size) {
        var which = types == null || types.isEmpty() ? EnumSet.allOf(Place.Type.class) : EnumSet.copyOf(types);
        return PageOf.of(places.findForAdmin(which, query == null ? "" : query.strip(), uncheckedOnly,
                PageOf.request(page, size, Sort.by("type", "name"))), p -> new Row(p.getId(), p.getType().name(),
                p.getSlug(), p.getName(), p.getArea(), p.getCity(), p.getStatus().name(), p.isVerified(),
                p.getVerifiedAt(), p.getUpdatedAt()));
    }

    /** Published places nobody has checked yet: the first number on the admin dashboard. */
    @Transactional(readOnly = true)
    public long uncheckedCount() {
        return places.countByVerifiedFalseAndStatus(Place.Status.PUBLISHED);
    }

    @Transactional(readOnly = true)
    public Saved get(long id) {
        return saved(find(id));
    }

    public Saved save(Long id, PlaceForm form, long by) {
        Place place = id == null ? new Place(form.type(), form.slug(), form.name()) : find(id);
        place.apply(form, by);
        return store(place, by);
    }

    public Saved changeStatus(long id, Place.Status status, long by) {
        Place place = find(id);
        place.changeStatus(status, by);
        return store(place, by);
    }

    public Saved markChecked(long id, Check check, long by) {
        Place place = find(id);
        place.markChecked(check.checkedBy().strip(), check.method(), clock.instant(), by);
        return store(place, by);
    }

    public Saved markUnchecked(long id, long by) {
        Place place = find(id);
        place.markUnchecked(by);
        return store(place, by);
    }

    public void delete(long id, long by) {
        find(id).markDeleted(by, clock.instant());
        cache.clear();
    }

    private Saved store(Place place, long by) {
        Place stored;
        try {
            stored = places.saveAndFlush(place);
        } catch (DataIntegrityViolationException e) {
            // The slug index, or the rules for people (consent, enrolment number) in the place table.
            throw ApiProblem.conflict("place.rejected", "Another place uses this short name, or a person is "
                    + "listed without recorded consent (and, for a lawyer, an enrolment number).");
        }
        Saved result = saved(stored);
        revisions.record(Revisions.Target.PLACE, stored.getId(), result, by);
        cache.clear();
        return result;
    }

    private Place find(long id) {
        return places.findById(id).orElseThrow(() -> ApiProblem.notFound("place.unknown", "There is no such place."));
    }

    private static Saved saved(Place p) {
        PlaceForm form = new PlaceForm(p.getType(), p.getSlug(), p.getName(), p.getCity(), p.getArea(), p.getWard(),
                p.getAddress(), p.getLatitude(), p.getLongitude(), p.getPhones(), p.getWhatsapp(), p.getWebsite(),
                p.getHours(), p.is24x7(), p.getDetails());
        return new Saved(p.getId(), p.getStatus().name(), p.isVerified(), p.getVerifiedAt(), p.getVerifiedBy(),
                p.getVerifyMethod(), form);
    }
}
