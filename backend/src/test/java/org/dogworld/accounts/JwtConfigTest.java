package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class JwtConfigTest {

    private final JwtConfig config = new JwtConfig();

    @Test
    void startingWithoutASecretFailsOutsideDevAndTest() {
        assertThatThrownBy(() -> config.jwtKey(properties("", false)))
                .hasMessageContaining("DOGWORLD_JWT_SECRET");
    }

    @Test
    void aShortSecretIsRefused() {
        assertThatThrownBy(() -> config.jwtKey(properties("too-short", true)))
                .hasMessageContaining("at least 32 bytes");
    }

    @Test
    void devMayUseARandomSecret() {
        assertThat(config.jwtKey(properties("", true)).getEncoded()).hasSize(32);
    }

    private static JwtProperties properties(String secret, boolean allowRandomSecret) {
        return new JwtProperties(secret, "dogworld", Duration.ofMinutes(15), Duration.ofDays(30),
                Duration.ofDays(1), Duration.ofDays(90), true, allowRandomSecret);
    }
}
