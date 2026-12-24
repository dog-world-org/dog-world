package org.dogworld;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.dogworld.directory.PlaceAdmin;
import org.dogworld.healthcard.HealthCard;
import org.dogworld.knowledge.KnowledgeAdmin;
import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.SiteSettings;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

/** The Phase 1 tables (V2), the content (V3) and the hand-written queries, on a real PostgreSQL. */
class Phase1IntegrationTest extends RealDatabase {

    @Autowired
    JdbcClient db;

    @Autowired
    MockMvc mvc;

    @Autowired
    HealthCard healthCards;

    @Autowired
    PlaceAdmin places;

    @Autowired
    KnowledgeAdmin knowledge;

    @Autowired
    SiteSettings site;

    @Test
    void theSeededContentIsServedFoodsBreedsAndTheLawGuide() throws Exception {
        long foods = db.sql("select count(*) from food_item where status = 'PUBLISHED' and deleted_at is null").query(Long.class).single();
        mvc.perform(get("/api/v1/foods")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(foods))
                .andExpect(jsonPath("$[?(@.slug == 'grapes')].verdict").value("TOXIC"));
        mvc.perform(get("/api/v1/breeds")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].indian").value(true));
        mvc.perform(get("/api/v1/street-dogs/guide")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].points.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    void firstAidWaitingForAVetIsNotShownOnALiveSite() throws Exception {
        long published = db.sql("select count(*) from article where kind = 'FIRST_AID' and status = 'PUBLISHED' and deleted_at is null")
                .query(Long.class).single();
        mvc.perform(get("/api/v1/first-aid")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(published));
        mvc.perform(get("/api/v1/first-aid/poisoning")).andExpect(status().isNotFound());
    }

    @Test
    void theDatabaseRefusesAPublishedFirstAidGuideWithoutAVet() {
        assertThatThrownBy(() -> db.sql("update article set status = 'PUBLISHED' where kind = 'FIRST_AID' and slug = 'poisoning'").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDirectoryComesFromTheDatabaseWithRoughLocationsAndNearestFirst() throws Exception {
        mvc.perform(get("/api/v1/directory").param("lat", "12.97").param("lng", "77.60").param("type", "HOSPITAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("HOSPITAL"))
                .andExpect(jsonPath("$[0].distanceKm").isNumber())
                .andExpect(jsonPath("$[0].locationApprox").value(true));
        mvc.perform(get("/api/v1/directory").param("type", "LAWYER")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/directory/cupa-rt-nagar")).andExpect(status().isOk())
                .andExpect(jsonPath("$.entry.name").isString());
    }

    @Test
    void noFeedingSpotIsShownUntilAnOfficialListIsEntered() throws Exception {
        mvc.perform(get("/api/v1/feeding-spots")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void searchFindsFoodsBreedsAndPlacesByTheStartOfAWord() throws Exception {
        mvc.perform(get("/api/v1/search").param("q", "grap")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.slug == 'grapes')].type").value("FOOD"))
                .andExpect(jsonPath("$[?(@.slug == 'grapes')].url").value(org.hamcrest.Matchers.hasItem(
                        org.hamcrest.Matchers.startsWith("/is-it-safe?q=Grapes"))));
        mvc.perform(get("/api/v1/search").param("q", "rajapal")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("BREED"));
        mvc.perform(get("/api/v1/search").param("q", "cessna")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].url").value(org.hamcrest.Matchers.startsWith("/directory/")));
        // Guides waiting for a vet are not found either.
        mvc.perform(get("/api/v1/search").param("q", "poisoning")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.type == 'FIRST_AID')]").isEmpty());
    }

    @Test
    void publicSettingsGiveTheCitiesAndMapTilesAndThePolicyAllowsThatHost() throws Exception {
        mvc.perform(get("/api/v1/settings/public")).andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultCity").value("Bengaluru"))
                .andExpect(jsonPath("$.mapTileUrl").value("https://tile.openstreetmap.org/{z}/{x}/{y}.png"))
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("img-src 'self' data: blob: https://tile.openstreetmap.org")));
        assertThat(site.cities()).containsExactly("Bengaluru");
    }

    @Test
    // Rolled back at the end: other tests count the users.
    @org.springframework.transaction.annotation.Transactional
    void aHealthCardIsSavedReadBackAndOnlyItsOwnerFindsIt() {
        long owner = newUser("dogs-owner@example.org");
        long stranger = newUser("stranger@example.org");
        LocalDate today = LocalDate.now();
        var health = new HealthCard.Health(
                List.of(new HealthCard.Vaccination("Rabies", today.minusYears(1), today.plusDays(5), "Dr Rao")),
                List.of(), List.of("Chicken"), List.of(), List.of(), List.of(new HealthCard.Weight(today, 18.5)), null, null);
        var form = new HealthCard.DogForm("Bruno", "Indie", "indie", "MALE", today.minusYears(3), true, true, null,
                "Brown", "Bengaluru", null, health);

        var saved = healthCards.create(owner, form);

        assertThat(healthCards.get(owner, saved.id()).health().vaccinations().getFirst().nextDue()).isEqualTo(today.plusDays(5));
        assertThat(healthCards.dueSoon(owner)).singleElement().satisfies(d -> assertThat(d.name()).isEqualTo("Rabies"));
        assertThat(db.sql("select next_due_date from dog where id = ?").param(saved.id()).query(LocalDate.class).single())
                .isEqualTo(today.plusDays(5));
        assertThat(db.sql("select health -> 'vaccinations' -> 0 ->> 'given_on' from dog where id = ?").param(saved.id())
                .query(String.class).single()).isEqualTo(today.minusYears(1).toString());
        assertThatThrownBy(() -> healthCards.get(stranger, saved.id())).isInstanceOf(ApiProblem.class);
        assertThat(healthCards.list(stranger)).isEmpty();

        healthCards.delete(owner, saved.id());
        assertThat(healthCards.list(owner)).isEmpty();
        assertThat(db.sql("select count(*) from dog where id = ? and deleted_at is not null").param(saved.id())
                .query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void adminListsFindPlacesAndContentAndADashboardCountWorks() {
        assertThat(places.list(null, "cupa", false, 0, 20).items()).isNotEmpty();
        assertThat(places.list(null, "", true, 0, 5).total()).isEqualTo(places.uncheckedCount() + countUnpublishedUnchecked());
        assertThat(knowledge.articles(List.of(), "", 0, 10).total()).isPositive();
        assertThat(knowledge.firstAidWaitingForVet()).isEqualTo(
                db.sql("select count(*) from article where kind = 'FIRST_AID' and reviewed_at is null and deleted_at is null")
                        .query(Long.class).single());
    }

    private long countUnpublishedUnchecked() {
        return db.sql("select count(*) from place where not verified and status <> 'PUBLISHED' and deleted_at is null")
                .query(Long.class).single();
    }

    private long newUser(String email) {
        return db.sql("""
                insert into app_user (email, password_hash, display_name, role) values (?, 'x', 'Test', 'USER')
                returning id""").param(email).query(Long.class).single();
    }
}
