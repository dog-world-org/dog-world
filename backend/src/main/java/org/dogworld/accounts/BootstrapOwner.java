package org.dogworld.accounts;

import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first OWNER at startup, from two environment variables, while no OWNER exists. */
@Component
class BootstrapOwner implements ApplicationRunner {

    private static final int MIN_PASSWORD_LENGTH = 10;
    private static final Logger log = LoggerFactory.getLogger(BootstrapOwner.class);

    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;
    private final Clock clock;

    BootstrapOwner(AppUserRepository users, PasswordEncoder passwords, Clock clock,
            @Value("${dogworld.bootstrap-owner-email}") String email,
            @Value("${dogworld.bootstrap-owner-password}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.clock = clock;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || users.existsByRole(Role.OWNER)) {
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            log.warn("No OWNER created: set DOGWORLD_BOOTSTRAP_OWNER_PASSWORD (at least 10 characters).");
            return;
        }
        AppUser owner = new AppUser(email, passwords.encode(password), "Owner", Role.OWNER);
        owner.markEmailVerified(clock.instant());
        users.save(owner);
        log.info("Created the first OWNER account.");
    }
}
