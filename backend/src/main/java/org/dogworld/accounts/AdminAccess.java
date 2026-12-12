package org.dogworld.accounts;

import java.util.function.Supplier;

import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

/**
 * Admin calls look the user up in the database, so disabling someone or changing their role
 * takes effect at once, without waiting for the access token to expire.
 */
@Component
class AdminAccess implements AuthorizationManager<RequestAuthorizationContext> {

    private final AppUserRepository users;

    AdminAccess(AppUserRepository users) {
        this.users = users;
    }

    @Override
    public AuthorizationResult authorize(Supplier<? extends Authentication> authentication,
            RequestAuthorizationContext context) {
        return new AuthorizationDecision(isAdmin(authentication.get()));
    }

    private boolean isAdmin(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            return false;
        }
        Long tokenVersion = token.getToken().getClaim("tv");
        return users.findById(Long.valueOf(token.getToken().getSubject()))
                .filter(user -> user.isActive() && user.getRole() != Role.USER)
                .filter(user -> tokenVersion != null && tokenVersion == user.getTokenVersion())
                .isPresent();
    }
}
