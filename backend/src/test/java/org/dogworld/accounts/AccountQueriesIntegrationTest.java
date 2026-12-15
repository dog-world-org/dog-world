package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.dogworld.RealDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/** The hand-written database queries, on a real PostgreSQL. Each test is rolled back. */
@Transactional
class AccountQueriesIntegrationTest extends RealDatabase {

    @Autowired
    AppUserRepository users;

    @Autowired
    UserTokenRepository tokens;

    @Autowired
    EntityManager database;

    private final Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
    private AppUser asha;
    private AppUser ravi;

    @BeforeEach
    void twoUsers() {
        asha = users.save(new AppUser("Asha@Example.org", "hash", "Asha", Role.USER));
        ravi = users.save(new AppUser("ravi@example.org", "hash", "Ravi", Role.OWNER));
    }

    @Test
    void emailsAreFoundWhateverTheCapitals() {
        assertThat(users.findByEmail("asha@EXAMPLE.org")).contains(asha);
        assertThat(users.findByEmail("nobody@example.org")).isEmpty();
    }

    @Test
    void usersAreFoundByRoleAndStatus() {
        assertThat(users.existsByRole(Role.OWNER)).isTrue();
        assertThat(users.findByRoleAndStatus(Role.OWNER, AppUser.Status.ACTIVE)).containsExactly(ravi);
        assertThat(users.findByRoleAndStatus(Role.ADMIN, AppUser.Status.ACTIVE)).isEmpty();
    }

    @Test
    void aSignInIsActiveOnlyForItsUserVersionAndTime() {
        UUID family = signIn(asha, "a", now.plusSeconds(60));

        assertThat(tokens.isSessionActive(family, asha.getId(), 0, now)).isTrue();
        assertThat(tokens.isSessionActive(family, ravi.getId(), 0, now)).isFalse();
        assertThat(tokens.isSessionActive(family, asha.getId(), 1, now)).isFalse();
        assertThat(tokens.isSessionActive(family, asha.getId(), 0, now.plusSeconds(61))).isFalse();
        asha.changeStatus(AppUser.Status.DISABLED);
        assertThat(tokens.isSessionActive(family, asha.getId(), 0, now)).isFalse();
    }

    @Test
    void theDeviceListHoldsOnlyOwnLiveSignIns() {
        UUID live = signIn(asha, "a", now.plusSeconds(60));
        signIn(asha, "b", now.minusSeconds(60));
        signIn(ravi, "c", now.plusSeconds(60));

        assertThat(tokens.findSessions(asha.getId(), now)).extracting(UserToken::getFamilyId).containsExactly(live);
    }

    @Test
    void nobodyCanDeleteSomeoneElsesSignIn() {
        UUID ashas = signIn(asha, "a", now.plusSeconds(60));

        assertThat(tokens.deleteSession(ravi.getId(), ashas, now)).isZero();
        assertThat(tokens.deleteSession(asha.getId(), ashas, now)).isPositive();
        assertThat(tokens.findSessions(asha.getId(), now)).isEmpty();
    }

    @Test
    void deletingOtherSignInsKeepsTheCurrentOne() {
        UUID current = signIn(asha, "a", now.plusSeconds(60));
        signIn(asha, "b", now.plusSeconds(60));
        UUID ravis = signIn(ravi, "c", now.plusSeconds(60));

        tokens.deleteOtherSessions(asha.getId(), current, now);

        assertThat(tokens.findSessions(asha.getId(), now)).extracting(UserToken::getFamilyId)
                .containsExactly(current);
        assertThat(tokens.findSessions(ravi.getId(), now)).extracting(UserToken::getFamilyId).containsExactly(ravis);
    }

    @Test
    void deletingByFamilyPurposeOrExpiryRemovesOnlyThose() {
        UUID family = signIn(asha, "a", now.plusSeconds(60));
        signIn(asha, "old", now.minusSeconds(60));
        tokens.save(UserToken.emailLink(asha, UserToken.Purpose.RESET_PASSWORD, "reset", now, now.plusSeconds(60)));

        tokens.deleteExpired(now);
        assertThat(tokens.findAll()).extracting(UserToken::getTokenHash).containsExactlyInAnyOrder("a", "reset");

        tokens.deleteFamily(family, null, now);
        assertThat(tokens.findAll()).extracting(UserToken::getTokenHash).containsExactly("reset");

        tokens.deleteByPurpose(asha.getId(), UserToken.Purpose.RESET_PASSWORD, asha.getId(), now);
        assertThat(tokens.findAll()).isEmpty();
        // Every row is still there, only marked.
        assertThat(count("select count(*) from user_token where deleted_at is not null")).isEqualTo(3);
    }

    @Test
    void aDeletedUserIsKeptButNotFoundAndTheEmailBecomesFree() {
        users.delete(asha);
        users.flush();
        database.clear();

        assertThat(users.findByEmail("asha@example.org")).isEmpty();
        assertThat(users.findById(asha.getId())).isEmpty();
        assertThat(users.findAll()).extracting(AppUser::getDisplayName).containsExactly("Ravi");
        assertThat(count("select count(*) from app_user where deleted_at is not null")).isEqualTo(1);
        users.saveAndFlush(new AppUser("asha@example.org", "hash", "New Asha", Role.USER));
        assertThat(users.findByEmail("asha@example.org")).get().extracting(AppUser::getDisplayName)
                .isEqualTo("New Asha");
    }

    @Test
    void deletingATokenThroughTheRepositoryOnlyMarksIt() {
        signIn(asha, "a", now.plusSeconds(60));

        tokens.deleteAll();
        tokens.flush();

        assertThat(count("select count(*) from user_token where deleted_at is not null")).isEqualTo(1);
    }

    private long count(String sql) {
        return ((Number) database.createNativeQuery(sql).getSingleResult()).longValue();
    }

    private UUID signIn(AppUser user, String hash, Instant expiresAt) {
        var session = new UserToken.Session(UUID.randomUUID(), false, now, new Device("browser", "203.0.113.x"));
        tokens.saveAndFlush(UserToken.refresh(user, hash, now, expiresAt, session));
        return session.id();
    }
}
