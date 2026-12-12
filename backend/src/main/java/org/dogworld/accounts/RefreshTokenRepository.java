package org.dogworld.accounts;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    // Locks the row, so the same token cannot be exchanged twice at the same moment.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshToken> findByTokenHashAndPurpose(String tokenHash, String purpose);

    @Modifying
    @Query("delete from RefreshToken t where t.familyId = :familyId")
    void deleteFamily(UUID familyId);

    @Modifying
    @Query("delete from RefreshToken t where t.user.id = :userId and t.purpose = 'REFRESH'")
    void deleteAllOfUser(Long userId);

    @Modifying
    @Query("delete from RefreshToken t where t.user.id = :userId and t.expiresAt < :now")
    void deleteExpired(Long userId, Instant now);
}
