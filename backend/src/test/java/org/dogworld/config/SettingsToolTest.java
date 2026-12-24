package org.dogworld.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.util.List;

import org.dogworld.config.SettingsTable.Setting;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;

class SettingsToolTest {

    private final SettingsTable table = mock();
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();

    @Test
    void listingNeverShowsASecret() throws Exception {
        when(table.all()).thenReturn(List.of(
                new Setting("server.port", "8080", false),
                new Setting("spring.mail.password", "c2VjcmV0LWJsb2I=", true)));

        run("", "settings", "list");

        assertThat(output.toString()).contains("server.port = 8080", "spring.mail.password = (encrypted)")
                .doesNotContain("c2VjcmV0");
    }

    @Test
    void theValueIsReadFromInputAndNotPrintedBack() throws Exception {
        when(table.all()).thenReturn(List.of(new Setting("spring.mail.password", "", true)));
        when(table.save("spring.mail.password", "token-123", true)).thenReturn(true);

        run("token-123\n", "settings", "set", "spring.mail.password", "--encrypt");

        verify(table).save("spring.mail.password", "token-123", true);
        assertThat(output.toString()).contains("(encrypted)").doesNotContain("token-123");
    }

    @Test
    void aMistypedOptionSavesNothing() {
        assertThatThrownBy(() -> run("token\n", "settings", "set", "name", "--encrpyt"))
                .hasMessage(SettingsTool.USAGE);

        org.mockito.Mockito.verifyNoInteractions(table);
    }

    @Test
    void helpPrintsTheUsageAndSavesNothing() throws Exception {
        run("value\n", "settings", "set", "--help");

        assertThat(output.toString()).contains(SettingsTool.USAGE);
        verify(table, never()).save(anyString(), anyString(), anyBoolean());
    }

    @Test
    void anUnknownSettingNameIsRefusedAndNothingIsSaved() throws Exception {
        when(table.all()).thenReturn(List.of(new Setting("server.port", "8080", false)));

        assertThatThrownBy(() -> run("9090\n", "settings", "set", "server.prot"))
                .hasMessageContaining("no setting called server.prot");

        verify(table, never()).save(anyString(), anyString(), anyBoolean());
    }

    @Test
    void aNameThatIsNotASettingNameIsRefusedEvenIfTheTableHadIt() throws Exception {
        when(table.all()).thenReturn(List.of(new Setting("--verbose", "x", false)));

        assertThatThrownBy(() -> run("1\n", "settings", "set", "--verbose"))
                .hasMessageContaining("no setting called --verbose");
        verify(table, never()).save(anyString(), anyString(), anyBoolean());
    }

    private void run(String typed, String... args) throws Exception {
        SettingsTool.run(args, table, new BufferedReader(new StringReader(typed)), new PrintStream(output));
    }
}
