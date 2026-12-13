package org.dogworld;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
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
                        "flyway_schema_history");
        assertThat(db.sql("select version from flyway_schema_history where success order by installed_rank")
                .query(String.class).list()).containsExactly("1", "2", "3", "4", "5");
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
    void theEmergencyListFromTheSeededTableShowsOnlySourcedHelplines() throws Exception {
        mvc.perform(get("/api/v1/emergency"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hospitals").isEmpty())
                .andExpect(jsonPath("$.rescue").isEmpty())
                .andExpect(jsonPath("$.helplines[*].phones[0]").value(
                        org.hamcrest.Matchers.containsInAnyOrder("1962", "1533", "112")));
    }
}
