package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.dogworld.accounts.Role.ADMIN;
import static org.dogworld.accounts.Role.OWNER;
import static org.dogworld.accounts.Role.USER;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Every row of the roles table: who may manage whom. */
class AccessPolicyTest {

    private final AccessPolicy policy = new AccessPolicy();

    @ParameterizedTest
    @CsvSource({
            "OWNER, OWNER, false", "OWNER, ADMIN, true", "OWNER, USER, true",
            "ADMIN, OWNER, false", "ADMIN, ADMIN, false", "ADMIN, USER, true",
            "USER,  OWNER, false", "USER,  ADMIN, false", "USER,  USER, false"})
    void whoMayDisableOrDeleteWhom(Role actor, Role target, boolean allowed) {
        assertThat(policy.canManage(user(1, actor), user(2, target))).isEqualTo(allowed);
    }

    @ParameterizedTest
    @CsvSource({"OWNER", "ADMIN", "USER"})
    void nobodyDisablesOrDeletesTheirOwnAccountHere(Role role) {
        assertThat(policy.canManage(user(1, role), user(1, role))).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "OWNER, ADMIN, USER, true", "OWNER, USER, ADMIN, true", "OWNER, USER, OWNER, true",
            "OWNER, ADMIN, OWNER, true", "OWNER, OWNER, ADMIN, false", "OWNER, OWNER, USER, false",
            "ADMIN, USER, ADMIN, false", "ADMIN, ADMIN, USER, false", "ADMIN, OWNER, USER, false",
            "USER, USER, ADMIN, false"})
    void onlyAnOwnerChangesRolesAndNeverAnotherOwners(Role actor, Role target, Role newRole, boolean allowed) {
        assertThat(policy.canChangeRole(user(1, actor), user(2, target), newRole, 2)).isEqualTo(allowed);
    }

    @Test
    void anOwnerMayStepDownOnlyWhileAnotherOwnerRemains() {
        AppUser owner = user(1, OWNER);

        assertThat(policy.canChangeRole(owner, owner, ADMIN, 2)).isTrue();
        assertThat(policy.canChangeRole(owner, owner, ADMIN, 1)).isFalse();
    }

    @Test
    void anAdminCannotMakeThemselvesOwner() {
        AppUser admin = user(1, ADMIN);

        assertThat(policy.canChangeRole(admin, admin, OWNER, 1)).isFalse();
    }

    @Test
    void aDisabledOwnerCanDoNothing() {
        AppUser owner = user(1, OWNER);
        TestData.setStatus(owner, AppUser.Status.DISABLED);

        assertThat(policy.canManage(owner, user(2, USER))).isFalse();
        assertThat(policy.canChangeRole(owner, user(2, USER), ADMIN, 2)).isFalse();
    }

    private static AppUser user(long id, Role role) {
        return TestData.user(id, role, "hash");
    }
}
