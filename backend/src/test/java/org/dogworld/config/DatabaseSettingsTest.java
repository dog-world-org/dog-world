package org.dogworld.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

/** What the app is told from outside, and how the stored settings reach Spring. */
class DatabaseSettingsTest {

    private static final Map<String, String> GIVEN = Map.of(
            "dogworld.db.url", "jdbc:postgresql://db/dogworld",
            "dogworld.db.user", "dog",
            "dogworld.db.password", "db-password",
            "dogworld.master-key", "the-key");

    @Test
    void valuesComeFromVmArguments() {
        var arguments = StartupArguments.read(GIVEN::get, name -> null);

        assertThat(arguments.url()).isEqualTo("jdbc:postgresql://db/dogworld");
        assertThat(arguments.masterKey()).isEqualTo("the-key");
    }

    @Test
    void orFromEnvironmentVariables() {
        Map<String, String> environment = Map.of("DOGWORLD_DB_URL", "u", "DOGWORLD_DB_USER", "n",
                "DOGWORLD_DB_PASSWORD", "p", "DOGWORLD_MASTER_KEY", "k");

        assertThat(StartupArguments.read(name -> null, environment::get))
                .isEqualTo(new StartupArguments("u", "n", "p", "k"));
    }

    @Test
    void aMissingValueStopsTheStartAndSaysHowToGiveIt() {
        var withoutKey = new HashMap<>(GIVEN);
        withoutKey.remove("dogworld.master-key");

        assertThatThrownBy(() -> StartupArguments.read(withoutKey::get, name -> null))
                .hasMessageContaining("-Ddogworld.master-key", "DOGWORLD_MASTER_KEY");
    }

    @Test
    void thePasswordAndKeyAreNotPrinted() {
        assertThat(StartupArguments.read(GIVEN::get, name -> null).toString())
                .doesNotContain("db-password", "the-key");
    }

    @Test
    void storedSettingsWinOverEverythingElseAndTheDatabaseIsTheOneGiven() {
        var environment = new MockEnvironment().withProperty("server.port", "1111");

        DatabaseSettings.add(environment, arguments(), complete());

        assertThat(environment.getProperty("server.port")).isEqualTo("8080");
        assertThat(environment.getProperty("spring.datasource.url")).isEqualTo("jdbc:postgresql://db/dogworld");
        assertThat(environment.getProperty("spring.datasource.password")).isEqualTo("db-password");
    }

    @Test
    void aMissingRequiredSettingStopsTheStartAndNamesIt() {
        Map<String, Object> settings = complete();
        settings.remove("dogworld.jwt.access-ttl");

        assertThatThrownBy(() -> DatabaseSettings.add(new MockEnvironment(), arguments(), settings))
                .hasMessageContaining("dogworld.jwt.access-ttl");
    }

    @Test
    void theUnitTestSwitchStopsItFromTouchingADatabase() {
        // Gradle runs the unit tests with the switch off, and there is no database to reach.
        var environment = new MockEnvironment();

        new DatabaseSettings().postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getProperty("spring.datasource.url")).isNull();
    }

    private static StartupArguments arguments() {
        return StartupArguments.read(GIVEN::get, name -> null);
    }

    private static Map<String, Object> complete() {
        Map<String, Object> settings = new HashMap<>();
        for (String name : new String[] {"dogworld.public-url", "dogworld.privacy-notice-version",
                "dogworld.jwt.issuer", "dogworld.jwt.access-ttl", "dogworld.jwt.refresh-ttl",
                "dogworld.jwt.short-refresh-ttl", "dogworld.jwt.max-session", "dogworld.jwt.secure-cookie",
                "dogworld.email.enabled"}) {
            settings.put(name, "x");
        }
        settings.put("server.port", "8080");
        return settings;
    }
}
