package org.dogworld.accounts;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Ping, page forwarding, access tokens and security rules. Needs no database. */
@WebMvcTest
@Import({SecurityConfig.class, JwtConfig.class, JwtService.class, AdminAccess.class})
@TestPropertySource(properties = "dogworld.jwt.secret=" + WebTest.SECRET)
class WebTest {

    static final String SECRET = "a-test-secret-that-is-long-enough-for-hs256";

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtService jwtService;

    @Autowired
    JwtEncoder encoder;

    @MockitoBean
    AuthService authService;

    @MockitoBean
    AppUserRepository users;

    @Test
    void pingAnswersOk() throws Exception {
        mvc.perform(get("/api/v1/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/emergency", "/first-aid/heatstroke", "/account/dogs/5", "/account/dogs/5/card"})
    void pageAddressesGoToTheReactApp(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/missing.js", "/assets/missing.js"})
    void missingFilesAreNotFound(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(forwardedUrl(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/unknown", "/api/v1/auth/me", "/api/v1/admin/users", "/actuator/env"})
    void protectedPathsNeedSignIn(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousChangesAreRefused() throws Exception {
        mvc.perform(post("/emergency")).andExpect(status().isUnauthorized());
    }

    @Test
    void aValidTokenIsAccepted() throws Exception {
        AppUser user = savedUser(Role.USER);

        mvc.perform(get("/api/v1/auth/me").with(bearer(jwtService.accessToken(user))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.email").value("someone@example.org"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void anExpiredTokenIsRefused() throws Exception {
        String token = token(encoder, "dogworld", Instant.now().minusSeconds(3600));

        mvc.perform(get("/api/v1/auth/me").with(bearer(token))).andExpect(status().isUnauthorized());
    }

    @Test
    void aTokenSignedWithAnotherSecretIsRefused() throws Exception {
        var otherKey = new javax.crypto.spec.SecretKeySpec(
                "another-secret-that-is-also-long-enough".getBytes(), "HmacSHA256");
        String token = token(NimbusJwtEncoder.withSecretKey(otherKey).build(), "dogworld", Instant.now());

        mvc.perform(get("/api/v1/auth/me").with(bearer(token))).andExpect(status().isUnauthorized());
    }

    @Test
    void aTokenFromAnotherIssuerIsRefused() throws Exception {
        String token = token(encoder, "someone-else", Instant.now());

        mvc.perform(get("/api/v1/auth/me").with(bearer(token))).andExpect(status().isUnauthorized());
    }

    @Test
    void usersCannotUseAdminApi() throws Exception {
        AppUser user = savedUser(Role.USER);

        mvc.perform(get("/api/v1/admin/users").with(bearer(jwtService.accessToken(user))))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OWNER", "ADMIN"})
    void ownersAndAdminsPassTheAdminRule(Role role) throws Exception {
        AppUser user = savedUser(role);

        // There is no admin endpoint yet, so "not found" means security let the request through.
        mvc.perform(get("/api/v1/admin/users").with(bearer(jwtService.accessToken(user))))
                .andExpect(status().isNotFound());
    }

    @Test
    void anOldTokenStopsWorkingForAdminApiAtOnce() throws Exception {
        AppUser user = savedUser(Role.ADMIN);
        String token = jwtService.accessToken(user);
        user.raiseTokenVersion();

        mvc.perform(get("/api/v1/admin/users").with(bearer(token))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"signin", "refresh", "signout"})
    void otherWebsitesCannotCallTheCookieEndpoints(String endpoint) throws Exception {
        mvc.perform(post("/api/v1/auth/" + endpoint)
                        .header("Origin", "https://evil.example")
                        .contentType("application/json")
                        .content("{\"email\":\"a@example.org\",\"password\":\"secret-password\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void refreshWithoutACookieIsRefused() throws Exception {
        mvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    void theRefreshCookieIsLockedDown() throws Exception {
        when(authService.signIn("a@example.org", "secret-password", false)).thenReturn(Optional.of(
                new AuthService.Tokens("access", "refresh", java.time.Duration.ofDays(1), false)));

        mvc.perform(post("/api/v1/auth/signin")
                        .contentType("application/json")
                        .content("{\"email\":\"a@example.org\",\"password\":\"secret-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"))
                .andExpect(cookie().httpOnly("dogworld_refresh", true))
                .andExpect(cookie().secure("dogworld_refresh", true))
                .andExpect(cookie().sameSite("dogworld_refresh", "Strict"))
                .andExpect(cookie().path("dogworld_refresh", "/api/v1/auth"));
    }

    @Test
    void repliesCarrySecurityHeadersAndNoCookie() throws Exception {
        mvc.perform(get("/api/v1/ping"))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void headRequestsForPagesAreAllowed() throws Exception {
        mvc.perform(head("/emergency")).andExpect(status().isOk());
    }

    private AppUser savedUser(Role role) {
        AppUser user = new AppUser("someone@example.org", "hash", "Someone", role);
        ReflectionTestUtils.setField(user, "id", 7L);
        when(users.findById(7L)).thenReturn(Optional.of(user));
        return user;
    }

    private static RequestPostProcessor bearer(String token) {
        return request -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }

    /** A token that lasts 15 minutes from the given time. */
    private static String token(JwtEncoder encoder, String issuer, Instant issuedAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("7")
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(900))
                .claim("role", "USER")
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
