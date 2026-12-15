package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What happens to an account once the policy has allowed a change. The database is mocked. */
class UserAdminServiceTest {

    private final AppUserRepository users = mock();
    private final UserTokenRepository tokens = mock();
    private final UserAdminService service = new UserAdminService(users, tokens, new AccessPolicy(), TestData.CLOCK);

    private final AppUser owner = stored(1, Role.OWNER);
    private final AppUser target = stored(2, Role.USER);

    @BeforeEach
    void oneActiveOwner() {
        when(users.findByRoleAndStatus(Role.OWNER, AppUser.Status.ACTIVE)).thenReturn(List.of(owner));
    }

    @Test
    void deletingOnlyMarksTheAccountAndSaysWhoDidIt() {
        service.delete(1L, 2L);

        assertThat(target.getStatus()).isEqualTo(AppUser.Status.DELETED);
        assertThat(target.getDeletedAt()).isEqualTo(TestData.NOW);
        assertThat(target.getDeletedBy()).isEqualTo(1L);
        assertThat(target.getTokenVersion()).isEqualTo(1);
        verify(users, never()).delete(any());
        verify(users, never()).deleteById(any());
        for (UserToken.Purpose purpose : UserToken.Purpose.values()) {
            verify(tokens).deleteByPurpose(2L, purpose, 1L, TestData.NOW);
        }
    }

    @Test
    void aDisabledAccountCanBeEnabledAgain() {
        service.setEnabled(1L, 2L, false);

        service.setEnabled(1L, 2L, true);

        assertThat(target.isActive()).isTrue();
    }

    @Test
    void aDeletedAccountCannotBeBroughtBack() {
        service.delete(1L, 2L);

        assertThatThrownBy(() -> service.setEnabled(1L, 2L, true))
                .extracting("body.properties.code").isEqualTo("user.unknown");
        assertThat(target.getStatus()).isEqualTo(AppUser.Status.DELETED);
    }

    @Test
    void theLastOwnerCannotStepDown() {
        assertThatThrownBy(() -> service.changeRole(1L, 1L, Role.USER))
                .extracting("body.properties.code").isEqualTo("user.not_allowed");

        assertThat(owner.getRole()).isEqualTo(Role.OWNER);
    }

    @Test
    void givingTheSameRoleAgainSignsNobodyOut() {
        service.changeRole(1L, 2L, Role.USER);

        assertThat(target.getTokenVersion()).isZero();
        verify(tokens, never()).deleteByPurpose(any(), any(), any(), any());
    }

    private AppUser stored(long id, Role role) {
        AppUser user = TestData.user(id, role, "hash");
        when(users.findById(id)).thenReturn(Optional.of(user));
        return user;
    }
}
