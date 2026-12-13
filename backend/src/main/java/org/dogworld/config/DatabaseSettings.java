package org.dogworld.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Runs before Spring Boot configures anything: every setting comes from the DOG_WORLD_PROPERTIES table and
 * takes priority over all other sources. Registered in META-INF/spring.factories.
 */
public class DatabaseSettings implements EnvironmentPostProcessor {

    /** Unit tests set this system property to "false", because they use no database. */
    static final String SWITCH = "dogworld.config.load";

    /** Without these the app cannot work safely, so it does not start. */
    private static final List<String> REQUIRED = List.of(
            "dogworld.public-url",
            "dogworld.privacy-notice-version",
            "dogworld.jwt.issuer",
            "dogworld.jwt.access-ttl",
            "dogworld.jwt.refresh-ttl",
            "dogworld.jwt.short-refresh-ttl",
            "dogworld.jwt.max-session",
            "dogworld.jwt.secure-cookie",
            "dogworld.email.enabled");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if ("false".equals(System.getProperty(SWITCH))) {
            return;
        }
        var arguments = StartupArguments.read(System::getProperty, System::getenv);
        try (Connection database = SettingsDatabase.open(arguments)) {
            var table = new SettingsTable(database, new SettingsCipher(arguments.masterKey()));
            add(environment, arguments, table.load());
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot read the settings table: " + e.getMessage(), e);
        }
    }

    static void add(ConfigurableEnvironment environment, StartupArguments arguments, Map<String, Object> settings) {
        List<String> missing = REQUIRED.stream().filter(name -> !settings.containsKey(name)).toList();
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "These settings are empty or missing in dog_world_properties: " + String.join(", ", missing));
        }
        settings.put("spring.datasource.url", arguments.url());
        settings.put("spring.datasource.username", arguments.user());
        settings.put("spring.datasource.password", arguments.password());
        environment.getPropertySources().addFirst(new MapPropertySource("dogworld-database", settings));
    }
}
