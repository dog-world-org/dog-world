package org.dogworld.accounts;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.Media;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Ping, page forwarding, headers and what anonymous callers may reach. Needs no database. */
// The directory and knowledge modules have their own tests.
@WebMvcTest(excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX,
        pattern = "org\\.dogworld\\.(directory|knowledge|healthcard|shop|search|admin)\\..*|org\\.dogworld\\.shared\\.PublicSettingsController"))
@Import({SignInThrottle.class, AccessPolicy.class, SecurityConfig.class, JwtConfig.class, ActiveSessionValidator.class, RateLimiter.class})
@TestSettings
class WebTest {

    @Autowired
    MockMvc mvc;

    // Only here so the controllers can be created. Nothing in this class tests them.
    // Saved items, suggestions and "my data" have their own tests.
    @MockitoBean
    MyDataService myData;

    @MockitoBean
    AuthService authService;

    @MockitoBean
    AccountService accounts;

    @MockitoBean
    UserTokenRepository tokens;

    @MockitoBean
    UserAdminService admin;

    @MockitoBean
    Media media;

    @Test
    void theEmergencyListNeedsNoSignIn() throws Exception {
        // Its controller lives in another module, so "not found" here means security let the call through.
        mvc.perform(get("/api/v1/emergency"))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/legal/faq", "/api/v1/faq", "/api/v1/legal/contacts", "/api/v1/providers/grooming", "/api/v1/providers/home-vet"})
    void legalHelpAndProviderListsNeedNoSignIn(String address) throws Exception {
        // Their controllers live in other modules, so "not found" here means security let the call through.
        mvc.perform(get(address)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/settings/public", "/api/v1/first-aid", "/api/v1/first-aid/poisoning",
            "/api/v1/foods", "/api/v1/breeds", "/api/v1/breeds/indie", "/api/v1/street-dogs/guide",
            "/api/v1/directory", "/api/v1/directory/cessna", "/api/v1/feeding-spots", "/api/v1/ngos",
            "/api/v1/shop-links", "/api/v1/search"})
    void publicContentNeedsNoSignIn(String address) throws Exception {
        // Their controllers live in other modules, so "not found" here means security let the call through.
        mvc.perform(get(address)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/me/dogs", "/api/v1/me/dogs/due-soon", "/api/v1/me/dogs/1/photo", "/api/v1/me/saved", "/api/v1/me/export",
            "/api/v1/admin/places", "/api/v1/admin/articles", "/api/v1/admin/dashboard", "/api/v1/admin/settings",
            "/api/v1/admin/suggestions", "/api/v1/first-aid/poisoning/extra"})
    void privateAndAdminAddressesGet401WhenNotSignedIn(String address) throws Exception {
        mvc.perform(get(address)).andExpect(status().isUnauthorized());
    }

    @Test
    void writingToPublicContentNeedsASignIn() throws Exception {
        mvc.perform(post("/api/v1/foods")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/directory")).andExpect(status().isUnauthorized());
    }

    @Test
    void otherLegalAddressesStayClosedToAnonymousCallers() throws Exception {
        mvc.perform(post("/api/v1/legal/faq")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/legal/draft-notes")).andExpect(status().isNotFound());
    }

    @Test
    void onlyReadingTheEmergencyListIsOpen() throws Exception {
        mvc.perform(post("/api/v1/emergency"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void pingAnswersWithStatusOk() throws Exception {
        mvc.perform(get("/api/v1/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/emergency", "/first-aid/heatstroke", "/account/dogs/5", "/account/dogs/5/card"})
    void pageAddressesAreForwardedToTheReactApp(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/missing.js", "/assets/missing.js"})
    void missingFileGets404NotTheReactApp(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(forwardedUrl(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/unknown", "/api/v1/me", "/api/v1/admin/users", "/actuator/env"})
    void protectedAddressesGet401WhenNotSignedIn(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousPostToAPageGets401() throws Exception {
        mvc.perform(post("/emergency")).andExpect(status().isUnauthorized());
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

    @Test
    void aPublicPictureNeedsNoSignInAndBrowsersMayKeepItAYear() throws Exception {
        when(media.readPublic(41L)).thenReturn(new Media.Stored(new byte[] {1, 2, 3}, "image/jpeg"));

        mvc.perform(get("/api/v1/media/public/41"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/jpeg"))
                .andExpect(header().string("Cache-Control", "max-age=31536000, public, immutable"))
                .andExpect(content().bytes(new byte[] {1, 2, 3}));
    }

    @Test
    void aPrivatePictureIsNotFoundAtThePublicAddress() throws Exception {
        when(media.readPublic(42L)).thenThrow(ApiProblem.notFound("photo.unknown", "There is no such photo."));

        mvc.perform(get("/api/v1/media/public/42")).andExpect(status().isNotFound());
    }
}
