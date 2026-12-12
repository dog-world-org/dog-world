package org.dogworld.accounts;

import java.time.Duration;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.server.ResponseStatusException;

/**
 * The access token is returned in the body; the app keeps it in memory and sends it as
 * "Authorization: Bearer". The refresh token only travels in a cookie that scripts cannot read.
 */
@RestController
@RequestMapping(AuthController.PATH)
class AuthController {

    static final String PATH = "/api/v1/auth";
    static final String COOKIE = "dogworld_refresh";

    record SignInRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 200) String password,
            Boolean rememberMe) {
    }

    record AccessToken(String accessToken, long expiresInSeconds) {
    }

    record Me(long id, String email, String role) {
    }

    private final AuthService authService;
    private final JwtProperties properties;

    AuthController(AuthService authService, JwtProperties properties) {
        this.authService = authService;
        this.properties = properties;
    }

    @PostMapping("/signin")
    ResponseEntity<AccessToken> signIn(@Valid @RequestBody SignInRequest body, HttpServletRequest request) {
        requireSameOrigin(request);
        var tokens = authService.signIn(body.email(), body.password(), Boolean.TRUE.equals(body.rememberMe()))
                .orElseThrow(() -> unauthorized("Wrong email or password"));
        return reply(tokens);
    }

    @PostMapping("/refresh")
    ResponseEntity<AccessToken> refresh(@CookieValue(name = COOKIE, required = false) String refreshToken,
            HttpServletRequest request) {
        requireSameOrigin(request);
        if (refreshToken == null) {
            throw unauthorized("Please sign in again");
        }
        var tokens = authService.refresh(refreshToken).orElseThrow(() -> unauthorized("Please sign in again"));
        return reply(tokens);
    }

    @PostMapping("/signout")
    ResponseEntity<Void> signOut(@CookieValue(name = COOKIE, required = false) String refreshToken,
            HttpServletRequest request) {
        requireSameOrigin(request);
        if (refreshToken != null) {
            authService.signOut(refreshToken);
        }
        return clearCookie();
    }

    @PostMapping("/signout-everywhere")
    ResponseEntity<Void> signOutEverywhere(@AuthenticationPrincipal Jwt jwt) {
        authService.signOutEverywhere(Long.valueOf(jwt.getSubject()));
        return clearCookie();
    }

    @GetMapping("/me")
    Me me(@AuthenticationPrincipal Jwt jwt) {
        return new Me(Long.parseLong(jwt.getSubject()), jwt.getClaimAsString("email"), jwt.getClaimAsString("role"));
    }

    private ResponseEntity<AccessToken> reply(AuthService.Tokens tokens) {
        // Without "remember me" the cookie is forgotten when the browser closes.
        Duration maxAge = tokens.rememberMe() ? tokens.refreshTtl() : Duration.ofSeconds(-1);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(tokens.refreshToken(), maxAge))
                .body(new AccessToken(tokens.accessToken(), properties.accessTtl().toSeconds()));
    }

    private ResponseEntity<Void> clearCookie() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
                .build();
    }

    private String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(properties.secureCookie())
                .sameSite("Strict")
                .path(PATH)
                .maxAge(maxAge)
                .build()
                .toString();
    }

    /** Browsers say where a request comes from. Refuse other websites. */
    private static void requireSameOrigin(HttpServletRequest request) {
        if (CorsUtils.isCorsRequest(request)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Requests from other websites are not allowed");
        }
    }

    private static ResponseStatusException unauthorized(String reason) {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, reason);
    }
}
