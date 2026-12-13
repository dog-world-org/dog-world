package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.dogworld.RealDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/** Deleting an account through the service, on a real PostgreSQL. Rolled back. */
@Transactional
class UserDeletionIntegrationTest extends RealDatabase {

    @Autowired
    UserAdminService service;

    @Autowired
    AppUserRepository users;

    @Autowired
    UserTokenRepository tokens;

    @Autowired
    EntityManager database;

    @Test
    void theAccountItsSignInsAndItsLinksAreAllMarkedAndNoneRemoved() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        AppUser owner = users.save(new AppUser("boss@example.org", "hash", "Boss", Role.OWNER));
        AppUser user = users.save(new AppUser("leaving@example.org", "hash", "Leaving", Role.USER));
        var session = new UserToken.Session(UUID.randomUUID(), false, now, new Device("browser", "203.0.113.x"));
        tokens.save(UserToken.refresh(user, "refresh-hash", now, now.plusSeconds(60), session));
        tokens.save(UserToken.emailLink(user, UserToken.Purpose.VERIFY_EMAIL, "verify-hash", now, now.plusSeconds(60)));

        service.delete(owner.getId(), user.getId());
        database.flush();

        assertThat(database.createNativeQuery("select count(*) from user_token where user_id = " + user.getId()
                + " and deleted_at is not null and deleted_by = " + owner.getId()).getSingleResult()).isEqualTo(2L);
        assertThat(database.createNativeQuery("select deleted_by from app_user where id = " + user.getId()
                + " and deleted_at is not null").getSingleResult()).isEqualTo(owner.getId());
    }
}
