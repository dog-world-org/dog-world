package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class BootstrapOwnerTest {

    private final AppUserRepository users = mock();
    private final PasswordEncoder passwords = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    @Test
    void createsAVerifiedOwnerWithAHashedPasswordWhenThereIsNone() {
        bootstrap("long-enough-password");

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.OWNER);
        assertThat(saved.getValue().isEmailVerified()).isTrue();
        assertThat(passwords.matches("long-enough-password", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void createsNothingWhenAnOwnerAlreadyExists() {
        when(users.existsByRole(Role.OWNER)).thenReturn(true);

        bootstrap("long-enough-password");

        verify(users, never()).save(any());
    }

    @Test
    void createsNothingWithAPasswordShorterThan10Characters() {
        bootstrap("too-short");

        verify(users, never()).save(any());
    }

    private void bootstrap(String password) {
        new BootstrapOwner(users, passwords, TestData.CLOCK, "owner@example.org", password).run(null);
    }
}
