package org.dogworld.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import org.dogworld.config.SettingsTable.Setting;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Reading and writing the settings table. JDBC is mocked. */
class SettingsTableTest {

    private final SettingsCipher cipher = new SettingsCipher(SettingsCipherTest.KEY);
    private final Setting secret = new Setting(SettingsTable.JWT_SECRET,
            cipher.encrypt(SettingsTable.JWT_SECRET, "the-stored-secret"), true);

    @Test
    void secretsAreDecryptedAndUnsetRowsAreLeftOut() throws SQLException {
        var database = new FakeSettingsDatabase(List.of(
                new Setting("server.port", "8080", false),
                new Setting("spring.mail.host", null, false),
                new Setting("dogworld.email.from", "", false),
                new Setting("spring.mail.password", cipher.encrypt("spring.mail.password", "token"), true),
                secret));

        Map<String, Object> settings = table(database).load();

        assertThat(settings).containsOnlyKeys("server.port", "spring.mail.password", SettingsTable.JWT_SECRET)
                .containsEntry("spring.mail.password", "token")
                .containsEntry(SettingsTable.JWT_SECRET, "the-stored-secret");
        verify(database.createSecret, never()).executeUpdate();
    }

    @Test
    void onTheFirstStartATokenSecretIsMadeAndStoredEncrypted() throws SQLException {
        var database = new FakeSettingsDatabase(List.of(new Setting(SettingsTable.JWT_SECRET, null, true)));

        String made = (String) table(database).load().get(SettingsTable.JWT_SECRET);

        var stored = ArgumentCaptor.forClass(String.class);
        verify(database.createSecret).setString(eq(1), stored.capture());
        assertThat(made).hasSizeGreaterThanOrEqualTo(32);
        assertThat(stored.getValue()).doesNotContain(made);
        assertThat(cipher.decrypt(SettingsTable.JWT_SECRET, stored.getValue())).isEqualTo(made);
    }

    @Test
    void savingASecretRowEncryptsEvenWhenNotAsked() throws SQLException {
        var database = new FakeSettingsDatabase(List.of(new Setting("spring.mail.password", null, true)));

        assertThat(table(database).save("spring.mail.password", "new-token", false)).isTrue();

        var stored = ArgumentCaptor.forClass(String.class);
        verify(database.insert).setString(eq(2), stored.capture());
        assertThat(cipher.decrypt("spring.mail.password", stored.getValue())).isEqualTo("new-token");
    }

    @Test
    void anOrdinarySettingIsStoredAsItIs() throws SQLException {
        var database = new FakeSettingsDatabase(List.of(new Setting("server.port", "8080", false)));

        table(database).save("server.port", "9090", false);

        verify(database.insert).setString(2, "9090");
        verify(database.insert).setBoolean(3, false);
    }

    @Test
    void savingNothingClearsTheRow() throws SQLException {
        var database = new FakeSettingsDatabase(List.of());

        table(database).save("spring.mail.host", "", false);

        verify(database.insert).setString(2, null);
    }

    private SettingsTable table(FakeSettingsDatabase database) {
        return new SettingsTable(database.connection, cipher);
    }
}
