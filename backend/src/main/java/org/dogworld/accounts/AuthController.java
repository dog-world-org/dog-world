package org.dogworld.accounts;

import java.time.Duration;
import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.dogworld.accounts.RateLimiter.Limit;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.cors.CorsUtils;

/**
 * Everything that works without being signed in. The access token is returned in the body; the app keeps it
 * in memory and sends it as "Authorization: Bearer". The refresh token only travels in a cookie that
 * scripts cannot read.
 */
@RestController
@RequestMapping(AuthController.PATH)
class AuthController {

    static final String PATH = "/api/v1/auth";
    static final String COOKIE = "dogworld_refresh";

    record SignUpRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull @Size(max = 200) String password,
            @NotBlank @Size(max = 80) String displayName,
            @NotNull @AssertTrue Boolean adult,
            @NotNull @AssertTrue Boolean privacyAccepted) {
    }

    record SignInRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 200) String password,
            Boolean rememberMe) {
    }

    record EmailRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    record TokenRequest(@NotBlank @Size(max = 100) String token) {
    }

    record ResetRequest(@NotBlank @Size(max = 100) String token, @NotNull @Size(max = 200) String password) {
    }

    record AccessToken(String accessToken, long expiresInSeconds) {
    }

    private final AuthService authService;
    private final AccountService accounts;
    private final RateLimiter limiter;
    private final SignInThrottle throttle;
    private final JwtProperties properties;

    AuthController(AuthService authService, AccountService accounts, RateLimiter limiter,
            SignInThrottle throttle, JwtProperties properties) {
        this.throttle = throttle;
        this.authService = authService;
        this.accounts = accounts;
        this.limiter = limiter;
        this.properties = properties;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void signUp(@Valid @RequestBody SignUpRequest body, HttpServletRequest request) {
        limiter.check(Limit.SIGNUP_IP, request.getRemoteAddr());
        limiter.check(Limit.SIGNUP_EMAIL, lowerCase(body.email()));
        try {
            accounts.signUp(body.email().strip(), body.password(), body.displayName().strip());
        } catch (DataIntegrityViolationException e) {
            // Two sign-ups for one email at the same moment. Answer as for any existing email.
        }
    }

    @PostMapping("/signin")
    ResponseEntity<AccessToken> signIn(@Valid @RequestBody SignInRequest body,
            @CookieValue(name = COOKIE, required = false) String oldRefreshToken, HttpServletRequest request) {
        requireSameOrigin(request);
        String ip = request.getRemoteAddr();
        limiter.check(Limit.SIGNIN_IP, ip);
        throttle.check(body.email(), ip);
        var tokens = authService
                .signIn(body.email(), body.password(), Boolean.TRUE.equals(body.rememberMe()), Device.of(request))
                .orElseThrow(() -> {
                    throttle.failed(body.email(), ip);
                    return ApiError.unauthorized("signin.failed", "Email or password is wrong.");
                });
        throttle.succeeded(body.email(), ip);
        if (oldRefreshToken != null) {
            authService.signOut(oldRefreshToken);
        }
        return reply(tokens);
    }

    @PostMapping("/refresh")
    ResponseEntity<AccessToken> refresh(@CookieValue(name = COOKIE, required = false) String refreshToken,
            HttpServletRequest request) {
        requireSameOrigin(request);
        limiter.check(Limit.REFRESH_IP, request.getRemoteAddr());
        if (refreshToken == null) {
            // Nobody signed in on this browser: not an error, so a signed-out visit shows no 401.
            return ResponseEntity.noContent().build();
        }
        return reply(authService.refresh(refreshToken, Device.of(request)).orElseThrow(AuthController::signInAgain));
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

    /** Needs an access token, unlike the others here. */
    @PostMapping("/signout-all")
    ResponseEntity<Void> signOutAll(@AuthenticationPrincipal Jwt jwt) {
        authService.signOutAll(Long.valueOf(jwt.getSubject()));
        return clearCookie();
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyEmail(@Valid @RequestBody TokenRequest body, HttpServletRequest request) {
        limiter.check(Limit.VERIFY_IP, request.getRemoteAddr());
        if (!accounts.verifyEmail(body.token())) {
            throw badLink();
        }
    }

    @PostMapping("/reset-request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void requestReset(@Valid @RequestBody EmailRequest body, HttpServletRequest request) {
        limiter.check(Limit.RESET_REQUEST_IP, request.getRemoteAddr());
        limiter.check(Limit.RESET_REQUEST_EMAIL, lowerCase(body.email()));
        accounts.requestPasswordReset(body.email().strip());
    }

    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reset(@Valid @RequestBody ResetRequest body, HttpServletRequest request) {
        limiter.check(Limit.RESET_IP, request.getRemoteAddr());
        if (!accounts.resetPassword(body.token(), body.password())) {
            throw badLink();
        }
    }

    private ResponseEntity<AccessToken> reply(AuthService.Tokens tokens) {
        // Without "remember me" the cookie has no Max-Age, so the browser forgets it when it closes.
        Duration maxAge = tokens.rememberMe() ? tokens.cookieTtl() : Duration.ofSeconds(-1);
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
            throw ApiError.forbidden("other_origin", "Requests from other websites are not allowed.");
        }
    }

    private static String lowerCase(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static ApiError signInAgain() {
        return ApiError.unauthorized("signin.again", "Please sign in again.");
    }

    private static ApiError badLink() {
        return ApiError.badRequest("link.invalid", "This link is wrong, already used or too old.");
    }
}
