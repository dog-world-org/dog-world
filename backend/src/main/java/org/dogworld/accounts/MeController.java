package org.dogworld.accounts;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's own account. Every method works only on the user named in the access token. */
@RestController
@RequestMapping("/api/v1/me")
class MeController {

    record Me(long id, String email, String displayName, String role, boolean emailVerified) {

        static Me of(AppUser user) {
            return new Me(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole().name(),
                    user.isEmailVerified());
        }
    }

    record ProfileRequest(@NotBlank @Size(max = 80) String displayName) {
    }

    record PasswordRequest(@NotNull @Size(max = 200) String currentPassword,
            @NotNull @Size(max = 200) String newPassword) {
    }

    record SignedInDevice(UUID id, String userAgent, String ip, Instant createdAt, Instant lastUsedAt,
            boolean current) {
    }

    private final AccountService accounts;
    private final AuthService authService;
    private final RateLimiter limiter;

    MeController(AccountService accounts, AuthService authService, RateLimiter limiter) {
        this.accounts = accounts;
        this.authService = authService;
        this.limiter = limiter;
    }

    @GetMapping
    Me me(@AuthenticationPrincipal Jwt jwt) {
        return Me.of(accounts.find(userId(jwt)));
    }

    @PutMapping
    Me update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfileRequest body) {
        return Me.of(accounts.rename(userId(jwt), body.displayName().strip()));
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PasswordRequest body) {
        limiter.check("password-user:" + jwt.getSubject(), 5, Duration.ofMinutes(15));
        accounts.changePassword(userId(jwt), sessionId(jwt), body.currentPassword(), body.newPassword());
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void resendVerification(@AuthenticationPrincipal Jwt jwt) {
        limiter.check("resend-user:" + jwt.getSubject(), 3, Duration.ofMinutes(15));
        accounts.resendVerification(userId(jwt));
    }

    @GetMapping("/sessions")
    List<SignedInDevice> sessions(@AuthenticationPrincipal Jwt jwt) {
        UUID current = sessionId(jwt);
        return authService.sessions(userId(jwt)).stream()
                .map(token -> new SignedInDevice(token.getFamilyId(), token.getUserAgent(), token.getIp(),
                        token.getSessionStartedAt(), token.getCreatedAt(), token.getFamilyId().equals(current)))
                .toList();
    }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void signOutDevice(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        if (!authService.signOutSession(userId(jwt), id)) {
            throw ApiError.notFound("session.unknown", "There is no such signed-in device.");
        }
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    private static UUID sessionId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("sid"));
    }
}
