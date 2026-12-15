package org.dogworld.accounts;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.NativeQuery;

interface AppUserRepository extends JpaRepository<AppUser, Long> {

    // The cast makes PostgreSQL ignore upper and lower case and use the index.
    @NativeQuery("select * from app_user where email = cast(:email as citext) and deleted_at is null")
    Optional<AppUser> findByEmail(String email);

    boolean existsByRole(Role role);

    /** Also locks the rows until the transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<AppUser> findByRoleAndStatus(Role role, AppUser.Status status);
}
