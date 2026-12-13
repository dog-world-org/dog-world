package org.dogworld.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SettingsCipherTest {

    static final String KEY = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final String OTHER_KEY = Base64.getEncoder()
            .encodeToString("fedcba9876543210fedcba9876543210".getBytes());

    private final SettingsCipher cipher = new SettingsCipher(KEY);

    @Test
    void whatIsEncryptedCanBeReadBackAndIsNotReadableAsStored() {
        String stored = cipher.encrypt("spring.mail.password", "s3cret-token");

        assertThat(stored).doesNotContain("s3cret");
        assertThat(cipher.decrypt("spring.mail.password", stored)).isEqualTo("s3cret-token");
    }

    @Test
    void theSameValueIsStoredDifferentlyEachTime() {
        assertThat(cipher.encrypt("a", "same")).isNotEqualTo(cipher.encrypt("a", "same"));
    }

    @Test
    void anotherMasterKeyCannotReadIt() {
        String stored = cipher.encrypt("a", "value");

        assertThatThrownBy(() -> new SettingsCipher(OTHER_KEY).decrypt("a", stored))
                .hasMessageContaining("Could not decrypt the setting a");
    }

    @Test
    void aValueCopiedToAnotherSettingIsRefused() {
        String stored = cipher.encrypt("spring.mail.password", "value");

        assertThatThrownBy(() -> cipher.decrypt("dogworld.jwt.secret", stored))
                .hasMessageContaining("Could not decrypt");
    }

    @Test
    void aChangedValueIsRefused() {
        byte[] bytes = Base64.getDecoder().decode(cipher.encrypt("a", "value"));
        bytes[bytes.length - 1] ^= 1;

        assertThatThrownBy(() -> cipher.decrypt("a", Base64.getEncoder().encodeToString(bytes)))
                .hasMessageContaining("Could not decrypt");
    }

    @ParameterizedTest
    @ValueSource(strings = {"plain-text", "", "AAAA"})
    void somethingThatWasNeverEncryptedIsRefused(String stored) {
        assertThatThrownBy(() -> cipher.decrypt("a", stored)).hasMessageContaining("Could not decrypt");
    }

    @ParameterizedTest
    @ValueSource(strings = {"short", "not base64 !!", "MDEyMzQ1Njc4OWFiY2RlZg=="})
    void theMasterKeyMustBe32Bytes(String key) {
        assertThatThrownBy(() -> new SettingsCipher(key)).hasMessageContaining("32 bytes");
    }
}
