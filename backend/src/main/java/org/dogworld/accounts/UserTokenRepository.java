package org.dogworld.accounts;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

interface UserTokenRepository extends JpaRepository<UserToken, Long> {

    // Locks the row, so the same token cannot be used twice at the same moment.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserToken> findByTokenHashAndPurpose(String tokenHash, UserToken.Purpose purpose);

    /** The current refresh token of each of the user's sign-ins, newest first. */
    @Query("""
            select t from UserToken t
            where t.user.id = :userId and t.purpose = org.dogworld.accounts.UserToken.Purpose.REFRESH
              and t.usedAt is null and t.expiresAt > :now
            order by t.createdAt desc""")
    List<UserToken> findSessions(Long userId, Instant now);

    @Query("""
            select count(t) > 0 from UserToken t
            where t.familyId = :familyId and t.usedAt is null and t.expiresAt > :now
              and t.user.id = :userId and t.user.tokenVersion = :tokenVersion
              and t.user.status = org.dogworld.accounts.AppUser.Status.ACTIVE""")
    boolean isSessionActive(UUID familyId, Long userId, int tokenVersion, Instant now);

    // Nothing is ever removed: ending a sign-in or using up a link marks the rows as deleted.

    /** Ends one sign-in of this user. Returns how many rows went, 0 when it is not theirs. */
    @Modifying
    @Query("""
            update UserToken t set t.deletedAt = :now, t.deletedBy = :userId
            where t.familyId = :familyId and t.user.id = :userId and t.deletedAt is null""")
    int deleteSession(Long userId, UUID familyId, Instant now);

    @Modifying
    @Query("""
            update UserToken t set t.deletedAt = :now, t.deletedBy = :by
            where t.familyId = :familyId and t.deletedAt is null""")
    void deleteFamily(UUID familyId, Long by, Instant now);

    @Modifying
    @Query("""
            update UserToken t set t.deletedAt = :now, t.deletedBy = :by
            where t.user.id = :userId and t.purpose = :purpose and t.deletedAt is null""")
    void deleteByPurpose(Long userId, UserToken.Purpose purpose, Long by, Instant now);

    @Modifying
    @Query("""
            update UserToken t set t.deletedAt = :now, t.deletedBy = :userId
            where t.user.id = :userId and t.familyId <> :keep and t.deletedAt is null""")
    void deleteOtherSessions(Long userId, UUID keep, Instant now);

    @Transactional
    @Modifying
    @Query("update UserToken t set t.deletedAt = :now where t.expiresAt < :now and t.deletedAt is null")
    void deleteExpired(Instant now);
}
