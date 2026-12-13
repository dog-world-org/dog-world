package org.dogworld;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Base64;

import org.dogworld.config.SettingsTool;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base for the tests that need a real PostgreSQL. The app starts exactly as it does when run: it is given the
 * database and the master key, and reads every setting from the table. Run with `gradle integrationTest`;
 * `gradle build` leaves these out. They fail when Docker is not running.
 */
@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
public abstract class RealDatabase {

    /** A secret saved with the command line tool before the app starts. */
    protected static final String MAIL_PASSWORD = "integration-test-mail-token";

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:19");

    static {
        POSTGRES.start();
        System.setProperty("dogworld.db.url", POSTGRES.getJdbcUrl());
        System.setProperty("dogworld.db.user", POSTGRES.getUsername());
        System.setProperty("dogworld.db.password", POSTGRES.getPassword());
        System.setProperty("dogworld.master-key",
                Base64.getEncoder().encodeToString("an-integration-test-master-key!!".getBytes()));
        saveSecret("spring.mail.password", MAIL_PASSWORD);
    }

    private static void saveSecret(String name, String value) {
        InputStream keyboard = System.in;
        try {
            System.setIn(new ByteArrayInputStream((value + "\n").getBytes()));
            SettingsTool.run(new String[] {"settings", "set", name, "--encrypt"});
        } catch (Exception e) {
            throw new IllegalStateException(e);
        } finally {
            System.setIn(keyboard);
        }
    }
}
