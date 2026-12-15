package org.dogworld.accounts;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** The dogworld.sign-in.* settings: how wrong passwords are slowed down. */
@ConfigurationProperties("dogworld.sign-in")
record SignInProperties(
        @DefaultValue("3") int freeAttempts,
        @DefaultValue("1s") Duration firstDelay,
        @DefaultValue("15m") Duration longestDelay,
        @DefaultValue("20") int addressFailures,
        @DefaultValue("15m") Duration addressLock) {
}
