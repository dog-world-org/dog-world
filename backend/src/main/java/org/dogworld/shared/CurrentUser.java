package org.dogworld.shared;

import org.springframework.security.oauth2.jwt.Jwt;

/** Who is calling: the user id in the access token's "sub" claim. The token was checked before this runs. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static long id(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
