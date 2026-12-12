package org.dogworld.accounts;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

interface AppUserRepository extends JpaRepository<AppUser, Long> {

    // The cast makes PostgreSQL ignore upper and lower case and use the index.
    @NativeQuery("select * from app_user where email = cast(:email as citext)")
    Optional<AppUser> findByEmail(String email);

    boolean existsByRole(Role role);
}
