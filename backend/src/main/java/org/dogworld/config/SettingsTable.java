package org.dogworld.config;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads and writes the DOG_WORLD_PROPERTIES table with plain JDBC, because Spring is not running yet. */
class SettingsTable {

    /** Signs access tokens. Made on the first start if it is still empty. */
    static final String JWT_SECRET = "dogworld.jwt.secret";

    record Setting(String name, String value, boolean encrypted) {
    }

    private final Connection database;
    private final SettingsCipher cipher;

    SettingsTable(Connection database, SettingsCipher cipher) {
        this.database = database;
        this.cipher = cipher;
    }

    /**
     * Every setting that has a value, decrypted. NULL (or nothing) means "not set", so it is left out and
     * the code's own default applies.
     */
    Map<String, Object> load() throws SQLException {
        Map<String, Object> settings = new LinkedHashMap<>();
        for (Setting setting : all()) {
            if (!setting.value().isEmpty()) {
                settings.put(setting.name(), setting.encrypted()
                        ? cipher.decrypt(setting.name(), setting.value())
                        : setting.value());
            }
        }
        if (!settings.containsKey(JWT_SECRET)) {
            settings.put(JWT_SECRET, createJwtSecret());
        }
        return settings;
    }

    List<Setting> all() throws SQLException {
        try (PreparedStatement query = database.prepareStatement(
                "select prop_key, prop_value, encrypted from dog_world_properties "
                        + "where deleted_at is null order by prop_key");
                ResultSet rows = query.executeQuery()) {
            List<Setting> settings = new ArrayList<>();
            while (rows.next()) {
                String value = rows.getString(2);
                settings.add(new Setting(rows.getString(1), value == null ? "" : value, rows.getBoolean(3)));
            }
            return settings;
        }
    }

    /**
     * Saves one value. It is encrypted when asked for, or when the row already holds a secret, so that a
     * secret is never written back as plain text by accident. Returns whether it was encrypted.
     */
    boolean save(String name, String value, boolean encrypt) throws SQLException {
        boolean encrypted = encrypt || all().stream().anyMatch(s -> s.name().equals(name) && s.encrypted());
        String stored = encrypted && !value.isEmpty() ? cipher.encrypt(name, value) : value;
        try (PreparedStatement insert = database.prepareStatement(
                "insert into dog_world_properties (prop_key, prop_value, encrypted) values (?, ?, ?) "
                        + "on conflict (prop_key) do update set prop_value = excluded.prop_value, "
                        + "encrypted = excluded.encrypted, updated_at = now(), deleted_at = null, deleted_by = null")) {
            insert.setString(1, name);
            insert.setString(2, stored.isEmpty() ? null : stored);
            insert.setBoolean(3, encrypted);
            insert.executeUpdate();
        }
        return encrypted;
    }

    private String createJwtSecret() throws SQLException {
        byte[] random = new byte[48];
        new SecureRandom().nextBytes(random);
        String secret = Base64.getEncoder().encodeToString(random);
        // Only fill an empty row: another server starting at the same moment may have been first.
        try (PreparedStatement update = database.prepareStatement(
                "update dog_world_properties set prop_value = ?, encrypted = true, updated_at = now() "
                        + "where prop_key = ? and coalesce(prop_value, '') = ''")) {
            update.setString(1, cipher.encrypt(JWT_SECRET, secret));
            update.setString(2, JWT_SECRET);
            if (update.executeUpdate() == 1) {
                return secret;
            }
        }
        return all().stream()
                .filter(s -> s.name().equals(JWT_SECRET) && !s.value().isEmpty())
                .map(s -> cipher.decrypt(JWT_SECRET, s.value()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "The row " + JWT_SECRET + " is missing from dog_world_properties."));
    }
}
