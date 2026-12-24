package org.dogworld;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

class StartupIntegrationTest extends RealDatabase {

    @Autowired
    JdbcClient db;

    @Autowired
    Environment environment;

    @Autowired
    MockMvc mvc;

    @Test
    void startingOnAnEmptyDatabaseCreatesTheTablesAndReportsHealthy() throws Exception {
        assertThat(db.sql("select tablename from pg_tables where schemaname = 'public'").query(String.class).list())
                .containsExactlyInAnyOrder("app_user", "user_token", "dog_world_properties", "place",
                        "article", "food_item", "breed", "dog", "shop_link", "suggestion", "content_revision",
                        "media_file", "site_setting", "flyway_schema_history");
        assertThat(db.sql("select version from flyway_schema_history where success order by installed_rank")
                .query(String.class).list()).containsExactly("1", "2", "3", "4");
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void settingsComeFromTheTableAndSecretsAreStoredEncrypted() {
        assertThat(environment.getProperty("dogworld.jwt.access-ttl")).isEqualTo("15m");
        assertThat(environment.getProperty("spring.mail.password")).isEqualTo(MAIL_PASSWORD);
        assertThat(environment.getProperty("dogworld.email.enabled")).isEqualTo("false");
        assertThat(environment.getProperty("spring.mail.host")).isNull();
        // The token secret was made on the first start and is not readable in the table.
        String stored = db.sql("select prop_value from dog_world_properties where prop_key = 'dogworld.jwt.secret'")
                .query(String.class).single();
        assertThat(stored).isNotBlank().isNotEqualTo(environment.getProperty("dogworld.jwt.secret"));
        assertThat(db.sql("select prop_value from dog_world_properties where prop_key = 'spring.mail.password'")
                .query(String.class).single()).doesNotContain(MAIL_PASSWORD);
    }

    @Test
    void theSeededContactsAreAllShownAsNotYetCheckedWithASource() throws Exception {
        mvc.perform(get("/api/v1/emergency"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hospitals.length()").value(14))
                .andExpect(jsonPath("$.rescue.length()").value(12))
                .andExpect(jsonPath("$.helplines.length()").value(6))
                .andExpect(jsonPath("$.hospitals[?(@.verified == true)]").isEmpty())
                .andExpect(jsonPath("$.rescue[?(@.verified == true)]").isEmpty())
                .andExpect(jsonPath("$.helplines[?(@.verified == true)]").isEmpty())
                .andExpect(jsonPath("$.hospitals[?(@.sourceUrl == null)]").isEmpty())
                .andExpect(jsonPath("$.rescue[?(@.sourceUrl == null)]").isEmpty())
                .andExpect(jsonPath("$.hospitals[?(@.slug == 'neha-yelahanka')]").isEmpty())
                .andExpect(jsonPath("$.hospitals[?(@.slug == 'sample-hospital')]").isEmpty());
    }

    @Test
    void theSingleMigrationStartsCleanWithoutMadeUpRowsOrOldColumns() {
        assertThat(db.sql("select count(*) from place where slug like 'sample-%'").query(Long.class).single()).isZero();
        assertThat(db.sql("select count(*) from dog_world_properties where prop_key = 'dogworld.emergency.show-unverified'")
                .query(Long.class).single()).isZero();
        assertThat(db.sql("select column_name from information_schema.columns where table_name = 'app_user'")
                .query(String.class).list()).doesNotContain("failed_logins", "locked_until").contains("deleted_at", "deleted_by");
        // Only citext is used; hashing and encryption happen in Java.
        assertThat(db.sql("select extname from pg_extension where extname <> 'plpgsql'").query(String.class).list())
                .containsExactly("citext");
        // Every table has the soft delete columns.
        assertThat(db.sql("select count(distinct table_name) from information_schema.columns where table_schema = 'public' "
                + "and column_name in ('deleted_at', 'deleted_by') and table_name <> 'flyway_schema_history'")
                .query(Long.class).single()).isEqualTo(13);
    }

    @Test
    void legalHelpListsOnlyOrganisationsNotLawyersAndHidesTheDraft() throws Exception {
        mvc.perform(get("/api/v1/legal/contacts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organisations.length()").value(4))
                .andExpect(jsonPath("$.organisations[0].name").value("CUPA (Compassion Unlimited Plus Action)"))
                .andExpect(jsonPath("$.organisations[?(@.slug == 'nalsa-15100')].phones[0]").value("15100"))
                .andExpect(jsonPath("$.organisations[?(@.primary == true)].slug").value("nalsa-15100"))
                .andExpect(jsonPath("$.organisations[?(@.slug == 'sahavarthin')]").isEmpty())
                .andExpect(jsonPath("$.organisations[?(@.verified == true)]").isEmpty())
                .andExpect(jsonPath("$.organisations[?(@.sourceUrl == null)]").isEmpty())
                .andExpect(jsonPath("$.lawyers").isEmpty());
    }

    @Test
    void theTenLegalFaqAnswersHaveSourcesADateAndNoReviewerYet() throws Exception {
        mvc.perform(get("/api/v1/legal/faq"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[0].slug").value("feeding-spots"))
                .andExpect(jsonPath("$[?(@.reviewedBy != null)]").isEmpty())
                .andExpect(jsonPath("$[?(@.lastReviewed == null)]").isEmpty())
                .andExpect(jsonPath("$[?(@.sources.length() == 0)]").isEmpty());
    }

    @Test
    void theSeventeenGeneralFaqsHaveTopicsSourcesADateAndNoReviewerYet() throws Exception {
        mvc.perform(get("/api/v1/faq"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(17))
                .andExpect(jsonPath("$[0].topic").value("RESCUE"))
                .andExpect(jsonPath("$[?(@.topic == 'RESCUE')].slug").value(org.hamcrest.Matchers.hasSize(5)))
                .andExpect(jsonPath("$[?(@.topic == 'STERILISATION')].slug").value(org.hamcrest.Matchers.hasSize(4)))
                .andExpect(jsonPath("$[?(@.topic == 'FEEDING')].slug").value(org.hamcrest.Matchers.hasSize(3)))
                .andExpect(jsonPath("$[?(@.topic == 'NEIGHBOURS')].slug").value(org.hamcrest.Matchers.hasSize(5)))
                .andExpect(jsonPath("$[?(@.reviewedBy != null)]").isEmpty())
                .andExpect(jsonPath("$[?(@.sources.length() == 0)]").isEmpty())
                .andExpect(jsonPath("$[?(@.vetReviewPending == true)].slug").value(
                        org.hamcrest.Matchers.containsInAnyOrder("injured-dog", "puppies-alone", "sterilise-biting", "dog-bite")));
    }

    @Test
    void onlyThePibSourceIsStillMarkedAsNotOpenedAndTheOldRulesNoteStays() {
        assertThat(db.sql("select distinct s ->> 'title' from article, jsonb_array_elements(sources) s "
                + "where kind = 'FAQ' and s ->> 'title' like '%could not open%'").query(String.class).list())
                .singleElement().asString().startsWith("PIB on the Animal Birth Control Rules 2023");
        assertThat(db.sql("select count(*) from article, jsonb_array_elements(sources) s "
                + "where kind = 'FAQ' and s ->> 'title' like '%written under the 2001 rules)'").query(Long.class).single())
                .isGreaterThan(0);
    }

    @Test
    void theLegalFaqDoesNotIncludeTheGeneralOnes() throws Exception {
        mvc.perform(get("/api/v1/legal/faq")).andExpect(jsonPath("$.length()").value(10));
    }

    @Test
    void groomingAndHomeVetListsShowTheSeededBusinessesAndHideTheDraft() throws Exception {
        mvc.perform(get("/api/v1/providers/home-vet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providers.length()").value(3))
                .andExpect(jsonPath("$.providers[0].name").value("Paws Nexus Pet Clinic"))
                .andExpect(jsonPath("$.providers[?(@.priceNote == null)]").isEmpty());
        mvc.perform(get("/api/v1/providers/grooming"))
                .andExpect(jsonPath("$.providers.length()").value(1))
                .andExpect(jsonPath("$.providers[0].serviceAreas.length()").value(27))
                .andExpect(jsonPath("$.providers[?(@.slug == 'tail-it-easy')]").isEmpty());
    }

    @Test
    void aMigrationCannotPublishALawyerWithoutConsentOrEnrolmentNumber() {
        String insert = "insert into place (type, slug, name, status, details) values ('LAWYER', ?, 'A. Lawyer', 'PUBLISHED', ?::jsonb)";

        assertThatThrownBy(() -> db.sql(insert).params("l1", "{\"enrolment_no\": \"KAR/1/2000\"}").update())
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> db.sql(insert).params("l2", "{\"consent_given_at\": \"2026-12-15\"}").update())
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(db.sql(insert).params("l3", "{\"enrolment_no\": \"KAR/1/2000\", \"consent_given_at\": \"2026-12-15\"}")
                .update()).isEqualTo(1);
        db.sql("update place set deleted_at = now() where slug = 'l3'").update();
    }
}
