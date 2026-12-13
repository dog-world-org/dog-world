package org.dogworld.accounts;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.test.context.TestPropertySource;

/** The settings web tests need. In the running app they come from the DOG_WORLD_PROPERTIES table. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@TestPropertySource(properties = {
        "dogworld.public-url=http://localhost:8080",
        "dogworld.privacy-notice-version=test-notice",
        "dogworld.jwt.secret=" + TestSettings.SECRET,
        "dogworld.jwt.issuer=dogworld",
        "dogworld.jwt.access-ttl=15m",
        "dogworld.jwt.refresh-ttl=30d",
        "dogworld.jwt.short-refresh-ttl=1d",
        "dogworld.jwt.max-session=90d",
        "dogworld.jwt.secure-cookie=true",
        // Long, so that a slow computer cannot let a delay end in the middle of a test.
        "dogworld.sign-in.first-delay=1m",
        "spring.mvc.problemdetails.enabled=true"})
@interface TestSettings {

    String SECRET = "a-test-secret-that-is-long-enough-for-hs256";
}
