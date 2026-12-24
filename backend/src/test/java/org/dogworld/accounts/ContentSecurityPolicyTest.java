package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ContentSecurityPolicyTest {

    @Test
    void theMapTileHostIsAllowedForPicturesOnly() {
        String policy = SecurityConfig.contentSecurityPolicy("https://tile.openstreetmap.org/{z}/{x}/{y}.png");

        assertThat(policy).contains("img-src 'self' data: blob: https://tile.openstreetmap.org;")
                .contains("default-src 'self';").contains("frame-ancestors 'none'").doesNotContain("unsafe");
    }

    @Test
    void aSubdomainPlaceholderBecomesAWildcard() {
        assertThat(SecurityConfig.tileOrigin("https://{s}.tiles.example.com/{z}/{x}/{y}.png?key=abc"))
                .isEqualTo("https://*.tiles.example.com");
    }

    @Test
    void aTileAddressThatCouldInjectIntoThePolicyIsIgnored() {
        assertThat(SecurityConfig.tileOrigin("https://evil.example;script-src *")).isEmpty();
        assertThat(SecurityConfig.tileOrigin("http://plain.example/{z}.png")).isEmpty();
        assertThat(SecurityConfig.tileOrigin(null)).isEmpty();
    }
}
