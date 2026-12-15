package org.dogworld.directory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.dogworld.RealDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Limit;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

/** The place entity and query on a real PostgreSQL: text[], jsonb and timestamps. Rolled back. */
@Transactional
class PlaceQueriesIntegrationTest extends RealDatabase {

    @Autowired
    PlaceRepository places;

    @Autowired
    EntityManager database;

    @Test
    void arraysAndJsonSurviveASaveAndRead() {
        Place place = published(Place.Type.HOSPITAL, "h1", "Bengaluru");
        ReflectionTestUtils.setField(place, "phones", new String[] {"080 1111", "080 2222"});
        ReflectionTestUtils.setField(place, "hours", Map.of("mon", List.of(List.of("09:00", "21:00"))));
        ReflectionTestUtils.setField(place, "details", Map.of("note", "Ring the bell"));
        ReflectionTestUtils.setField(place, "is24x7", true);
        places.saveAndFlush(place);
        database.clear();

        Place read = places.findById((Long) ReflectionTestUtils.getField(place, "id")).orElseThrow();

        assertThat(read.getPhones()).containsExactly("080 1111", "080 2222");
        assertThat(read.getHours()).containsEntry("mon", List.of(List.of("09:00", "21:00")));
        assertThat(read.getDetails()).containsEntry("note", "Ring the bell");
        assertThat(read.is24x7()).isTrue();
    }

    @Test
    void onlyPublishedPlacesOfTheTypeInTheCityOrEverywhereAreFound() {
        published(Place.Type.SHELTER, "here", "bengaluru");
        published(Place.Type.SHELTER, "everywhere", null);
        published(Place.Type.SHELTER, "elsewhere", "Mysuru");
        published(Place.Type.NGO, "other-type", "Bengaluru");
        Place draft = new Place(Place.Type.SHELTER, "draft", "draft");
        places.saveAndFlush(draft);

        assertThat(places.findPublished(Set.of(Place.Type.SHELTER), "Bengaluru", Limit.of(10)))
                .extracting(Place::getSlug).containsExactly("everywhere", "here");
    }

    @Test
    void aDeletedPlaceIsKeptButNotShownAndItsShortNameBecomesFree() {
        Place place = published(Place.Type.SHELTER, "gone", "Bengaluru");

        places.delete(place);
        places.flush();
        database.clear();

        assertThat(places.findPublished(Set.of(Place.Type.SHELTER), "Bengaluru", Limit.of(10))).isEmpty();
        assertThat(database.createNativeQuery("select count(*) from place where slug = 'gone' and deleted_at is not null")
                .getSingleResult()).isEqualTo(1L);
        published(Place.Type.SHELTER, "gone", "Bengaluru");
    }

    private Place published(Place.Type type, String slug, String city) {
        Place place = new Place(type, slug, slug);
        ReflectionTestUtils.setField(place, "status", Place.Status.PUBLISHED);
        ReflectionTestUtils.setField(place, "city", city);
        return places.saveAndFlush(place);
    }
}
