package org.dogworld.accounts;

import java.time.Clock;
import java.util.UUID;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * An access token only works while its sign-in does. So signing out, a password reset or a change of role
 * takes effect at once. This is one indexed query for each signed-in request.
 */
@Component
class ActiveSessionValidator implements OAuth2TokenValidator<Jwt> {

    private final UserTokenRepository tokens;

    private final Clock clock;

    ActiveSessionValidator(UserTokenRepository tokens, Clock clock) {
        this.tokens = tokens;
        this.clock = clock;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        String sessionId = jwt.getClaimAsString("sid");
        Number tokenVersion = jwt.getClaim("tv");
        boolean active = sessionId != null && tokenVersion != null && tokens.isSessionActive(
                UUID.fromString(sessionId), Long.valueOf(jwt.getSubject()), tokenVersion.intValue(), clock.instant());

        return active
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "The sign-in has ended", null));
    }
}
