package org.dogworld.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.flywaydb.core.Flyway;

/** Brings the database up to date and opens it. Flyway runs here, so the settings table exists first. */
final class SettingsDatabase {

    private SettingsDatabase() {
    }

    static Connection open(StartupArguments arguments) throws SQLException {
        try {
            Flyway.configure()
                    .dataSource(arguments.url(), arguments.user(), arguments.password())
                    .load()
                    .migrate();
            return DriverManager.getConnection(arguments.url(), arguments.user(), arguments.password());
        } catch (RuntimeException | SQLException e) {
            throw new IllegalStateException("Cannot prepare the database at " + arguments.url()
                    + ". Check that it is running and that the user and password are right. " + e.getMessage(), e);
        }
    }
}
