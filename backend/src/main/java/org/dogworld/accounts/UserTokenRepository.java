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

    /** Ends one sign-in of this user. Returns how many rows went, 0 when it is not theirs. */
    @Modifying
    @Query("delete from UserToken t where t.familyId = :familyId and t.user.id = :userId")
    int deleteSession(Long userId, UUID familyId);

    @Modifying
    @Query("delete from UserToken t where t.familyId = :familyId")
    void deleteFamily(UUID familyId);

    @Modifying
    @Query("delete from UserToken t where t.user.id = :userId and t.purpose = :purpose")
    void deleteByPurpose(Long userId, UserToken.Purpose purpose);

    @Modifying
    @Query("""
            delete from UserToken t
            where t.user.id = :userId and t.familyId <> :keep""")
    void deleteOtherSessions(Long userId, UUID keep);

    @Transactional
    @Modifying
    @Query("delete from UserToken t where t.expiresAt < :now")
    void deleteExpired(Instant now);
}
