package org.dogworld.accounts;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The dogworld.jwt.* settings. */
@ConfigurationProperties("dogworld.jwt")
record JwtProperties(
        String secret,
        String issuer,
        Duration accessTtl,
        Duration refreshTtl,
        Duration shortRefreshTtl,
        Duration maxSession,
        boolean secureCookie) {
}
