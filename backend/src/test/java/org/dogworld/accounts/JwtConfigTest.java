package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JwtConfigTest {

    private final JwtConfig config = new JwtConfig();

    @ParameterizedTest
    @ValueSource(strings = {"", "too-short", "31-bytes-is-one-byte-too-short!"})
    void startingWithoutASecretOf32BytesFails(String secret) {
        assertThatThrownBy(() -> config.jwtKey(properties(secret)))
                .hasMessageContaining("dogworld.jwt.secret must be at least 32 bytes");
    }

    @Test
    void theSecretFromTheSettingsSignsTheTokens() {
        String secret = "a-test-secret-that-is-long-enough-for-hs256";

        assertThat(config.jwtKey(properties(secret)).getEncoded()).isEqualTo(secret.getBytes());
    }

    private static JwtProperties properties(String secret) {
        return new JwtProperties(secret, "dogworld", Duration.ofMinutes(15), Duration.ofDays(30),
                Duration.ofDays(1), Duration.ofDays(90), true);
    }
}
