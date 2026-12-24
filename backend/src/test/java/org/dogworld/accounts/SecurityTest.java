package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import com.jayway.jsonpath.JsonPath;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * HTTP behaviour through the real security rules, controllers and services: status codes, cookies, tokens
 * and roles. Only the database and email are mocked.
 */
// The directory and knowledge modules have their own tests.
@WebMvcTest(excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX,
        pattern = "org\\.dogworld\\.(directory|knowledge|healthcard|shop|search|admin)\\..*|org\\.dogworld\\.shared\\.(PublicSettingsController|MediaController)"))
@Import({SignInThrottle.class, UserAdminService.class, AccessPolicy.class, SecurityConfig.class, JwtConfig.class, JwtService.class, ActiveSessionValidator.class, RateLimiter.class,
        AuthService.class, AccountService.class, PasswordRules.class})
@TestSettings
class SecurityTest {

    private static final String PASSWORD = "purple-kettle-runs-far";

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtDecoder decoder;

    @Autowired
    JwtEncoder encoder;

    @Autowired
    JwtService jwtService;

    @Autowired
    PasswordEncoder passwords;

    @Autowired
    RateLimiter limiter;

    // Saved items, suggestions and "my data" have their own tests.
    @MockitoBean
    MyDataService myData;

    @MockitoBean
    AppUserRepository users;

    @MockitoBean
    UserTokenRepository tokens;

    @MockitoBean
    EmailSender emails;

    @Autowired
    SignInThrottle throttle;

    /** The signed-in user the mocked database knows. */
    private AppUser user;

    /** Their sign-in: the refresh cookie "refresh-1" and the matching access token. */
    private UserToken session;

    @BeforeEach
    void oneSignedInUser() {
        limiter.clear();
        throttle.clear();
        user = TestData.user(7, Role.USER, passwords.encode(PASSWORD));
        when(users.findByEmail(TestData.EMAIL)).thenReturn(Optional.of(user));
        when(users.findById(7L)).thenReturn(Optional.of(user));

        Instant now = Instant.now();
        session = TestData.refreshToken(user, "refresh-1", now, now.plusSeconds(3600), false);
        when(tokens.findByTokenHashAndPurpose(SecureTokens.hash("refresh-1"), UserToken.Purpose.REFRESH))
                .thenReturn(Optional.of(session));
        when(tokens.isSessionActive(eq(session.getFamilyId()), eq(7L), eq(0), any())).thenReturn(true);
        when(tokens.findSessions(eq(7L), any())).thenReturn(List.of(session));
    }

    @Test
    void accessTokenNamesUserRoleSignInAndExpiresIn15Minutes() {
        Jwt token = decoder.decode(accessToken());

        assertThat(token.getClaimAsString("iss")).isEqualTo("dogworld");
        assertThat(token.getSubject()).isEqualTo("7");
        assertThat(token.getClaimAsString("email")).isEqualTo(TestData.EMAIL);
        assertThat(token.getClaimAsString("role")).isEqualTo("USER");
        assertThat(token.getClaimAsString("sid")).isEqualTo(session.getFamilyId().toString());
        assertThat(token.getExpiresAt()).isEqualTo(token.getIssuedAt().plusSeconds(900));
    }

    // Each refusal below copies a token that works and changes one thing, so only that change can be the reason.

    @Test
    void copyOfValidTokenWithNothingChangedIsAccepted() throws Exception {
        Jwt real = decoder.decode(accessToken());

        String copy = sign(encoder, claims(real).build());

        assertThat(getStatus("/api/v1/me", copy)).isEqualTo(200);
    }

    @Test
    void expiredTokenGets401() throws Exception {
        Jwt real = decoder.decode(accessToken());
        String expired = sign(encoder, claims(real)
                .issuedAt(Instant.now().minusSeconds(3600))
                .expiresAt(Instant.now().minusSeconds(1800))
                .build());

        assertThat(getStatus("/api/v1/me", expired)).isEqualTo(401);
    }

    @Test
    void tokenSignedWithAnotherSecretGets401() throws Exception {
        Jwt real = decoder.decode(accessToken());
        var otherKey = new SecretKeySpec("another-secret-that-is-also-long-enough".getBytes(), "HmacSHA256");

        String forged = sign(NimbusJwtEncoder.withSecretKey(otherKey).build(), claims(real).build());

        assertThat(getStatus("/api/v1/me", forged)).isEqualTo(401);
    }

    @Test
    void tokenFromAnotherIssuerGets401() throws Exception {
        Jwt real = decoder.decode(accessToken());

        String other = sign(encoder, claims(real).issuer("someone-else").build());

        assertThat(getStatus("/api/v1/me", other)).isEqualTo(401);
    }

    @Test
    void userWhoEditsTheirRoleToOwnerGets401() throws Exception {
        String token = accessToken();
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                .replace("\"USER\"", "\"OWNER\"");
        String edited = parts[0] + "." + base64(payload) + "." + parts[2];

        assertThat(getStatus("/api/v1/admin/users", edited)).isEqualTo(401);
    }

    @Test
    void unsignedTokenGets401() throws Exception {
        String[] parts = accessToken().split("\\.");

        String unsigned = base64("{\"alg\":\"none\"}") + "." + parts[1] + ".";

        assertThat(getStatus("/api/v1/me", unsigned)).isEqualTo(401);
    }

    @Test
    void userGets403OnAdminAddresses() throws Exception {
        MockHttpServletResponse response = send(get("/api/v1/admin/users"), accessToken());

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("\"code\":\"forbidden\"");
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OWNER", "ADMIN"})
    void ownerAndAdminPassTheAdminRule(Role role) throws Exception {
        ReflectionTestUtils.setField(user, "role", role);
        when(users.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(user)));

        assertThat(getStatus("/api/v1/admin/users", accessToken())).isEqualTo(200);
    }

    @Test
    void userCannotDisableAnotherAccount() throws Exception {
        AppUser target = account(8, Role.USER);

        assertThat(setEnabled(8, false).getStatus()).isEqualTo(403);
        assertThat(target.isActive()).isTrue();
    }

    @Test
    void adminDisablesAUserAndThatUserIsSignedOut() throws Exception {
        ReflectionTestUtils.setField(user, "role", Role.ADMIN);
        AppUser target = account(8, Role.USER);

        assertThat(setEnabled(8, false).getStatus()).isEqualTo(204);
        assertThat(target.isActive()).isFalse();
        assertThat(target.getTokenVersion()).isEqualTo(1);
        verify(tokens).deleteByPurpose(eq(8L), eq(UserToken.Purpose.REFRESH), eq(7L), any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OWNER", "ADMIN"})
    void adminCannotTouchAnOwnerOrAnotherAdmin(Role targetRole) throws Exception {
        ReflectionTestUtils.setField(user, "role", Role.ADMIN);
        AppUser target = account(8, targetRole);

        MockHttpServletResponse refused = setEnabled(8, false);
        assertThat(refused.getStatus()).isEqualTo(403);
        assertThat(refused.getContentAsString()).contains("user.not_allowed");
        assertThat(send(MockMvcRequestBuilders.delete("/api/v1/admin/users/8"), accessToken()).getStatus())
                .isEqualTo(403);
        assertThat(setRole(8, Role.USER).getStatus()).isEqualTo(403);
        assertThat(target.getStatus()).isEqualTo(AppUser.Status.ACTIVE);
        assertThat(target.getRole()).isEqualTo(targetRole);
        verify(tokens, never()).deleteByPurpose(any(), any(), any(), any());
    }

    @Test
    void ownerCannotDemoteOrDeleteAnotherOwner() throws Exception {
        ReflectionTestUtils.setField(user, "role", Role.OWNER);
        AppUser other = account(8, Role.OWNER);

        assertThat(setRole(8, Role.ADMIN).getStatus()).isEqualTo(403);
        assertThat(send(MockMvcRequestBuilders.delete("/api/v1/admin/users/8"), accessToken()).getStatus())
                .isEqualTo(403);
        assertThat(other.getRole()).isEqualTo(Role.OWNER);
    }

    @Test
    void ownerMakesAUserAnAdminAndTheOldTokensStop() throws Exception {
        ReflectionTestUtils.setField(user, "role", Role.OWNER);
        AppUser target = account(8, Role.USER);

        assertThat(setRole(8, Role.ADMIN).getStatus()).isEqualTo(204);
        assertThat(target.getRole()).isEqualTo(Role.ADMIN);
        assertThat(target.getTokenVersion()).isEqualTo(1);
    }

    @Test
    void unknownRoleGets400() throws Exception {
        ReflectionTestUtils.setField(user, "role", Role.OWNER);

        assertThat(send(MockMvcRequestBuilders.put("/api/v1/admin/users/8/role")
                .contentType("application/json").content("{\"role\":\"KING\"}"), accessToken()).getStatus())
                .isEqualTo(400);
    }

    @Test
    void adminSeesTheListButNotAnOwnersEmail() throws Exception {
        ReflectionTestUtils.setField(user, "role", Role.ADMIN);
        AppUser owner = account(8, Role.OWNER);
        ReflectionTestUtils.setField(owner, "email", "owner@example.org");
        when(users.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(user, owner)));

        String list = send(get("/api/v1/admin/users"), accessToken()).getContentAsString();

        assertThat(list).contains(TestData.EMAIL).doesNotContain("owner@example.org").doesNotContain("argon2");
    }

    @Test
    void listIsLimitedTo100PerPage() throws Exception {
        ReflectionTestUtils.setField(user, "role", Role.OWNER);

        assertThat(getStatus("/api/v1/admin/users?size=101", accessToken())).isEqualTo(400);
    }

    @Test
    void tokenOfAnEndedSignInGets401Everywhere() throws Exception {
        String token = accessToken();
        when(tokens.isSessionActive(any(), any(), eq(0), any())).thenReturn(false);

        assertThat(getStatus("/api/v1/me", token)).isEqualTo(401);
        assertThat(getStatus("/api/v1/admin/users", token)).isEqualTo(401);
    }

    @Test
    void signInReturnsAnAccessTokenThatWorks() throws Exception {
        MockHttpServletResponse response = signIn(TestData.EMAIL, PASSWORD, false);
        var saved = ArgumentCaptor.forClass(UserToken.class);
        verify(tokens).save(saved.capture());
        when(tokens.isSessionActive(eq(saved.getValue().getFamilyId()), eq(7L), eq(0), any())).thenReturn(true);

        String accessToken = JsonPath.read(response.getContentAsString(), "$.accessToken");

        assertThat(getStatus("/api/v1/me", accessToken)).isEqualTo(200);
    }

    @Test
    void wrongPasswordAndUnknownEmailGetTheSameAnswer() throws Exception {
        MockHttpServletResponse wrong = signIn(TestData.EMAIL, "wrong-password", false);
        MockHttpServletResponse unknown = signIn("nobody@example.org", "wrong-password", false);

        assertThat(wrong.getStatus()).isEqualTo(401);
        assertThat(unknown.getStatus()).isEqualTo(401);
        assertThat(unknown.getContentAsString()).isEqualTo(wrong.getContentAsString()).contains("signin.failed");
    }

    @Test
    void repeatedWrongPasswordsMustWait() throws Exception {
        for (int attempt = 0; attempt < 4; attempt++) {
            assertThat(signIn("nobody@example.org", "wrong-password", false).getStatus()).isEqualTo(401);
        }

        MockHttpServletResponse response = signIn("nobody@example.org", "wrong-password", false);

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isNotNull();
        assertThat(response.getContentAsString()).contains("too_many_requests");
    }

    @Test
    void theOwnerCanStillSignInWhileSomeoneElseIsGuessing() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            perform(MockMvcRequestBuilders.post("/api/v1/auth/signin")
                    .with(request -> {
                        request.setRemoteAddr("198.51.100.9");
                        return request;
                    })
                    .contentType("application/json")
                    .content("{\"email\":\"%s\",\"password\":\"wrong\"}".formatted(TestData.EMAIL)));
        }

        assertThat(signIn(TestData.EMAIL, PASSWORD, false).getStatus()).isEqualTo(200);
    }

    @Test
    void correctPasswordClearsTheCountOfSignInAttempts() throws Exception {
        for (int attempt = 0; attempt < 3; attempt++) {
            signIn(TestData.EMAIL, "wrong-password", false);
        }
        assertThat(signIn(TestData.EMAIL, PASSWORD, false).getStatus()).isEqualTo(200);

        signIn(TestData.EMAIL, "wrong-password", false);

        assertThat(signIn(TestData.EMAIL, PASSWORD, false).getStatus()).isEqualTo(200);
    }

    @Test
    void fourthSignUpForOneEmailGets429HoweverItIsSpelled() throws Exception {
        for (String email : List.of("new@example.org", "New@example.org", "NEW@example.org")) {
            assertThat(signUp(email, PASSWORD, true, true).getStatus()).isEqualTo(202);
        }

        assertThat(signUp("new@Example.org", PASSWORD, true, true).getStatus()).isEqualTo(429);
    }

    @Test
    void fourthResetRequestForOneEmailGets429SoAnInboxCannotBeFlooded() throws Exception {
        String body = "{\"email\":\"%s\"}".formatted(TestData.EMAIL);
        for (int i = 0; i < 3; i++) {
            assertThat(post("/api/v1/auth/reset-request", body).getStatus()).isEqualTo(202);
        }

        assertThat(post("/api/v1/auth/reset-request", body).getStatus()).isEqualTo(429);
        verify(emails, times(3)).send(eq(TestData.EMAIL), any(), any());
    }

    @Test
    void signInStoresOnlyAHashOfTheCookieAndAShortenedAddress() throws Exception {
        String cookie = signIn(TestData.EMAIL, PASSWORD, false).getCookie(AuthController.COOKIE).getValue();

        var saved = ArgumentCaptor.forClass(UserToken.class);
        verify(tokens).save(saved.capture());
        assertThat(saved.getValue().getTokenHash()).isNotEqualTo(cookie).isEqualTo(SecureTokens.hash(cookie));
        assertThat(saved.getValue().getIp()).isEqualTo("127.0.0.x");
    }

    @Test
    void newNameIsSavedWithoutSurroundingSpaces() throws Exception {
        assertThat(rename("  Asha R  ").getStatus()).isEqualTo(200);

        assertThat(user.getDisplayName()).isEqualTo("Asha R");
    }

    @Test
    void aSavedItemWithAnUnknownTypeOrAnOddSlugGets400AndNothingIsStored() throws Exception {
        for (String item : List.of("{\"type\":\"HEALTH_CARD\",\"slug\":\"bruno\"}",
                "{\"type\":\"BREED\",\"slug\":\"../me\"}",
                "{\"type\":\"BREED\",\"slug\":\"indie\",\"title\":\"%s\"}".formatted("a".repeat(161)))) {
            var response = send(MockMvcRequestBuilders.put("/api/v1/me/saved").contentType("application/json")
                    .content("{\"items\":[" + item + "]}"), accessToken());
            assertThat(response.getStatus()).as(item).isEqualTo(400);
        }
        verifyNoInteractions(myData);
    }

    @Test
    void aGoodSavedListIsPassedOnWithItsTitles() throws Exception {
        var response = send(MockMvcRequestBuilders.put("/api/v1/me/saved").contentType("application/json")
                .content("{\"items\":[{\"type\":\"BREED\",\"slug\":\"indie\",\"title\":\"Indie\"}]}"),
                accessToken());

        assertThat(response.getStatus()).isEqualTo(200);
        verify(myData).changeSaved(7L, List.of(new MyDataService.SavedItem("BREED", "indie", "Indie")));
    }

    @Test
    void blankOrTooLongNameGets400AndKeepsTheOldOne() throws Exception {
        assertThat(rename("   ").getStatus()).isEqualTo(400);
        assertThat(rename("a".repeat(81)).getStatus()).isEqualTo(400);

        assertThat(user.getDisplayName()).isEqualTo("Asha");
    }

    @ParameterizedTest
    @CsvSource({"signin, 10", "signup, 10", "verify-email, 10", "reset-request, 10", "reset, 10", "refresh, 60"})
    void eachAddressLimitsAttemptsFromOneNetworkAddress(String endpoint, int limit) throws Exception {
        // A different email and token each time, so only the network address is counted.
        String body = "{\"email\":\"n%d@example.org\",\"password\":\"purple-kettle-runs-far\",\"displayName\":\"N\","
                + "\"adult\":true,\"privacyAccepted\":true,\"token\":\"t%d\"}";
        for (int i = 0; i < limit; i++) {
            assertThat(post("/api/v1/auth/" + endpoint, body.formatted(i, i)).getStatus()).isNotEqualTo(429);
        }

        assertThat(post("/api/v1/auth/" + endpoint, body.formatted(limit, limit)).getStatus()).isEqualTo(429);
    }

    @Test
    void refreshCookieIsHiddenFromScriptsSecureAndSentOnlyToAuthAddresses() throws Exception {
        Cookie cookie = signIn(TestData.EMAIL, PASSWORD, false).getCookie(AuthController.COOKIE);

        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isTrue();
        assertThat(cookie.getAttribute("SameSite")).isEqualTo("Strict");
        assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
    }

    @Test
    void refreshWithoutAnyCookieAnswers204SoASignedOutVisitSeesNoError() throws Exception {
        MockHttpServletResponse reply = perform(MockMvcRequestBuilders.post("/api/v1/auth/refresh"));

        assertThat(reply.getStatus()).isEqualTo(204);
        assertThat(reply.getContentAsString()).isEmpty();
        assertThat(reply.getCookie(AuthController.COOKIE)).isNull();
    }

    @Test
    void withRememberMeTheCookieIsKeptFor30Days() throws Exception {
        Cookie cookie = signIn(TestData.EMAIL, PASSWORD, true).getCookie(AuthController.COOKIE);

        assertThat(cookie.getMaxAge()).isEqualTo(30 * 24 * 60 * 60);
    }

    @Test
    void withoutRememberMeTheBrowserForgetsTheCookieOnClose() throws Exception {
        Cookie cookie = signIn(TestData.EMAIL, PASSWORD, false).getCookie(AuthController.COOKIE);

        assertThat(cookie.getMaxAge()).isEqualTo(-1);
    }

    @Test
    void reusedRefreshCookieGets401AndRevokesTheSignIn() throws Exception {
        MockHttpServletResponse first = refresh("refresh-1");
        MockHttpServletResponse again = refresh("refresh-1");

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(first.getCookie(AuthController.COOKIE).getValue()).isNotEqualTo("refresh-1");
        assertThat(again.getStatus()).isEqualTo(401);
        verify(tokens).deleteFamily(eq(session.getFamilyId()), any(), any());
    }

    @Test
    void signOutDeletesTheSignInAndClearsTheCookie() throws Exception {
        MockHttpServletResponse response = perform(MockMvcRequestBuilders.post("/api/v1/auth/signout")
                .cookie(new Cookie(AuthController.COOKIE, "refresh-1")));

        assertThat(response.getStatus()).isEqualTo(204);
        assertThat(response.getCookie(AuthController.COOKIE).getMaxAge()).isZero();
        verify(tokens).deleteFamily(eq(session.getFamilyId()), any(), any());
    }

    @Test
    void signingInAgainInTheSameBrowserEndsThePreviousSignIn() throws Exception {
        perform(MockMvcRequestBuilders.post("/api/v1/auth/signin")
                .cookie(new Cookie(AuthController.COOKIE, "refresh-1"))
                .contentType("application/json")
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(TestData.EMAIL, PASSWORD)));

        verify(tokens).deleteFamily(eq(session.getFamilyId()), any(), any());
    }

    @Test
    void signOutEverywhereNeedsSignInAndRevokesEveryRefreshToken() throws Exception {
        assertThat(perform(MockMvcRequestBuilders.post("/api/v1/auth/signout-all")).getStatus()).isEqualTo(401);
        verify(tokens, never()).deleteByPurpose(any(), any(), any(), any());

        MockHttpServletResponse response =
                send(MockMvcRequestBuilders.post("/api/v1/auth/signout-all"), accessToken());

        assertThat(response.getStatus()).isEqualTo(204);
        verify(tokens).deleteByPurpose(eq(7L), eq(UserToken.Purpose.REFRESH), eq(7L), any());
    }

    @Test
    void deviceListMarksThisDeviceAndHidesTheTokenHash() throws Exception {
        String list = send(get("/api/v1/me/sessions"), accessToken()).getContentAsString();

        assertThat((boolean) JsonPath.read(list, "$[0].current")).isTrue();
        assertThat((String) JsonPath.read(list, "$[0].ip")).isEqualTo("203.0.113.x");
        assertThat(list).doesNotContain(SecureTokens.hash("refresh-1"));
    }

    @Test
    void signingOutSomeoneElsesDeviceGets404() throws Exception {
        UUID someoneElses = UUID.randomUUID();

        MockHttpServletResponse response =
                send(MockMvcRequestBuilders.delete("/api/v1/me/sessions/" + someoneElses), accessToken());

        assertThat(response.getStatus()).isEqualTo(404);
        // Only ever asked for the signed-in user's own sign-ins.
        verify(tokens).deleteSession(eq(7L), eq(someoneElses), any());
    }

    @Test
    void signingOutOwnOtherDeviceGets204() throws Exception {
        UUID other = UUID.randomUUID();
        when(tokens.deleteSession(eq(7L), eq(other), any())).thenReturn(1);

        assertThat(send(MockMvcRequestBuilders.delete("/api/v1/me/sessions/" + other), accessToken()).getStatus())
                .isEqualTo(204);
    }

    @Test
    void signUpGivesTheSameAnswerForNewAndExistingEmails() throws Exception {
        MockHttpServletResponse fresh = signUp("new@example.org", PASSWORD, true, true);
        MockHttpServletResponse existing = signUp(TestData.EMAIL, PASSWORD, true, true);

        assertThat(fresh.getStatus()).isEqualTo(202);
        assertThat(existing.getStatus()).isEqualTo(202);
        assertThat(existing.getContentAsString()).isEqualTo(fresh.getContentAsString());
    }

    @ParameterizedTest
    @CsvSource({"false, true", "true, false"})
    void signUpWithoutBothConfirmationsGets400AndSavesNothing(boolean adult, boolean privacy) throws Exception {
        assertThat(signUp("new@example.org", PASSWORD, adult, privacy).getStatus()).isEqualTo(400);

        verify(users, never()).save(any());
    }

    @Test
    void weakPasswordGets400WithACodeThePageCanTranslate() throws Exception {
        MockHttpServletResponse response = signUp("new@example.org", "password123", true, true);

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getContentAsString()).contains("password.too_common");
    }

    @Test
    void anotherWebsiteCannotRefresh() throws Exception {
        MockHttpServletResponse refused = perform(MockMvcRequestBuilders.post("/api/v1/auth/refresh")
                .header("Origin", "https://evil.example")
                .cookie(new Cookie(AuthController.COOKIE, "refresh-1")));

        assertThat(refused.getStatus()).isEqualTo(403);
        assertThat(session.isUsed()).isFalse();
    }

    @Test
    void anotherWebsiteCannotSignTheUserOut() throws Exception {
        MockHttpServletResponse refused = perform(MockMvcRequestBuilders.post("/api/v1/auth/signout")
                .header("Origin", "https://evil.example")
                .cookie(new Cookie(AuthController.COOKIE, "refresh-1")));

        assertThat(refused.getStatus()).isEqualTo(403);
        verify(tokens, never()).deleteFamily(any(), any(), any());
    }

    @Test
    void anotherWebsiteCannotSignTheBrowserIn() throws Exception {
        MockHttpServletResponse refused = perform(MockMvcRequestBuilders.post("/api/v1/auth/signin")
                .header("Origin", "https://evil.example")
                .contentType("application/json")
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(TestData.EMAIL, PASSWORD)));

        assertThat(refused.getStatus()).isEqualTo(403);
        assertThat(refused.getCookie(AuthController.COOKIE)).isNull();
    }

    @Test
    void ourOwnPagesMayCallTheCookieAddresses() throws Exception {
        MockHttpServletResponse response = perform(MockMvcRequestBuilders.post("/api/v1/auth/refresh")
                .header("Origin", "http://localhost")
                .cookie(new Cookie(AuthController.COOKIE, "refresh-1")));

        assertThat(response.getStatus()).isEqualTo(200);
    }

    private MockHttpServletResponse rename(String name) throws Exception {
        return send(MockMvcRequestBuilders.put("/api/v1/me")
                .contentType("application/json")
                .content("{\"displayName\":\"%s\"}".formatted(name)), accessToken());
    }

    /** A second account the mocked database knows. */
    private AppUser account(long id, Role role) {
        AppUser account = TestData.user(id, role, "argon2-hash");
        when(users.findById(id)).thenReturn(Optional.of(account));
        return account;
    }

    private MockHttpServletResponse setEnabled(long id, boolean enabled) throws Exception {
        return send(MockMvcRequestBuilders.put("/api/v1/admin/users/" + id + "/enabled")
                .contentType("application/json").content("{\"enabled\":%s}".formatted(enabled)), accessToken());
    }

    private MockHttpServletResponse setRole(long id, Role role) throws Exception {
        return send(MockMvcRequestBuilders.put("/api/v1/admin/users/" + id + "/role")
                .contentType("application/json").content("{\"role\":\"%s\"}".formatted(role)), accessToken());
    }

    private String accessToken() {
        return jwtService.accessToken(user, session.getFamilyId());
    }

    private MockHttpServletResponse signIn(String email, String password, boolean rememberMe) throws Exception {
        return post("/api/v1/auth/signin",
                "{\"email\":\"%s\",\"password\":\"%s\",\"rememberMe\":%s}".formatted(email, password, rememberMe));
    }

    private MockHttpServletResponse signUp(String email, String password, boolean adult, boolean privacy)
            throws Exception {
        return post("/api/v1/auth/signup",
                "{\"email\":\"%s\",\"password\":\"%s\",\"displayName\":\"N\",\"adult\":%s,\"privacyAccepted\":%s}"
                        .formatted(email, password, adult, privacy));
    }

    private MockHttpServletResponse refresh(String cookie) throws Exception {
        return perform(MockMvcRequestBuilders.post("/api/v1/auth/refresh")
                .cookie(new Cookie(AuthController.COOKIE, cookie)));
    }

    private MockHttpServletResponse post(String path, String json) throws Exception {
        return perform(MockMvcRequestBuilders.post(path).contentType("application/json").content(json));
    }

    private int getStatus(String path, String accessToken) throws Exception {
        return send(get(path), accessToken).getStatus();
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder request, String accessToken) throws Exception {
        return perform(request.header("Authorization", "Bearer " + accessToken));
    }

    private MockHttpServletResponse perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request).andReturn().getResponse();
    }

    private static JwtClaimsSet.Builder claims(Jwt token) {
        return JwtClaimsSet.builder().claims(claims -> claims.putAll(token.getClaims()));
    }

    private static String sign(JwtEncoder encoder, JwtClaimsSet claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private static String base64(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}
