package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Sign in, refresh and sign out against a real PostgreSQL. Skipped when Docker is not available. */
@SpringBootTest(properties = {
        "dogworld.bootstrap-owner-email=owner@example.org",
        "dogworld.bootstrap-owner-password=test-only-password"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class SignInTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19");

    @Autowired
    MockMvc mvc;

    @Autowired
    AppUserRepository users;

    @Autowired
    RefreshTokenRepository refreshTokens;

    @BeforeEach
    void unlockTheOwner() {
        AppUser owner = users.findByEmail("owner@example.org").orElseThrow();
        owner.loginSucceeded();
        users.save(owner);
    }

    @Test
    void theOwnerCanSignInWithTheEmailInAnyCaseAndUseTheAccessToken() throws Exception {
        MvcResult result = signIn("Owner@Example.ORG", "test-only-password");

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        String accessToken = JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyHashesOfRefreshTokensAreStored() throws Exception {
        Cookie cookie = refreshCookie(signIn("owner@example.org", "test-only-password"));

        assertThat(refreshTokens.findAll())
                .extracting("tokenHash")
                .contains(AuthService.hash(cookie.getValue()))
                .doesNotContain(cookie.getValue());
    }

    @Test
    void wrongPasswordsAndUnknownEmailsAreRefused() throws Exception {
        assertThat(signIn("owner@example.org", "wrong-password").getResponse().getStatus()).isEqualTo(401);
        assertThat(signIn("nobody@example.org", "test-only-password").getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void fiveWrongPasswordsLockTheAccount() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            signIn("owner@example.org", "wrong-password");
        }

        assertThat(signIn("owner@example.org", "test-only-password").getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void usingARefreshTokenTwiceEndsThatSignIn() throws Exception {
        Cookie first = refreshCookie(signIn("owner@example.org", "test-only-password"));
        MvcResult refreshed = mvc.perform(post("/api/v1/auth/refresh").cookie(first))
                .andExpect(status().isOk())
                .andReturn();
        Cookie second = refreshCookie(refreshed);
        assertThat(second.getValue()).isNotEqualTo(first.getValue());

        mvc.perform(post("/api/v1/auth/refresh").cookie(first)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(second)).andExpect(status().isUnauthorized());
    }

    @Test
    void signOutEndsThatSignIn() throws Exception {
        Cookie cookie = refreshCookie(signIn("owner@example.org", "test-only-password"));

        mvc.perform(post("/api/v1/auth/signout").cookie(cookie)).andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
    }

    @Test
    void signOutEverywhereEndsAllSignInsAndOldAdminTokens() throws Exception {
        MvcResult laptop = signIn("owner@example.org", "test-only-password");
        Cookie phone = refreshCookie(signIn("owner@example.org", "test-only-password"));
        String accessToken = JsonPath.read(laptop.getResponse().getContentAsString(), "$.accessToken");

        mvc.perform(post("/api/v1/auth/signout-everywhere").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/auth/refresh").cookie(refreshCookie(laptop))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(phone)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());
    }

    private MvcResult signIn(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/signin")
                        .contentType("application/json")
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andReturn();
    }

    private static Cookie refreshCookie(MvcResult result) {
        return result.getResponse().getCookie(AuthController.COOKIE);
    }
}
