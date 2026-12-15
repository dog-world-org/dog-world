package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class ActiveSessionValidatorTest {

    private final UserTokenRepository tokens = mock();
    private final ActiveSessionValidator validator = new ActiveSessionValidator(tokens, TestData.CLOCK);
    private final UUID session = UUID.randomUUID();

    @Test
    void acceptsATokenOnlyWhenThatUserSessionAndVersionAreStillActive() {
        when(tokens.isSessionActive(session, 7L, 3, TestData.NOW)).thenReturn(true);

        assertThat(validator.validate(token(session, 3)).hasErrors()).isFalse();
        assertThat(validator.validate(token(session, 2)).hasErrors()).isTrue();
        assertThat(validator.validate(token(UUID.randomUUID(), 3)).hasErrors()).isTrue();
    }

    @Test
    void refusesATokenThatNamesNoSignIn() {
        Jwt withoutSession = Jwt.withTokenValue("t").header("alg", "HS256").subject("7").claim("tv", 0).build();

        assertThat(validator.validate(withoutSession).hasErrors()).isTrue();
        verifyNoInteractions(tokens);
    }

    private static Jwt token(UUID session, int version) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("7")
                .claim("sid", session.toString()).claim("tv", version).build();
    }
}
