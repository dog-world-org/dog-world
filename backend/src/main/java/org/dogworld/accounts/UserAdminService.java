package org.dogworld.accounts;

import java.time.Clock;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What OWNERs and ADMINs do to accounts. Every change is allowed or refused by AccessPolicy. */
@Service
@Transactional
class UserAdminService {

    private final AppUserRepository users;
    private final UserTokenRepository tokens;
    private final AccessPolicy policy;
    private final Clock clock;

    UserAdminService(AppUserRepository users, UserTokenRepository tokens, AccessPolicy policy, Clock clock) {
        this.users = users;
        this.tokens = tokens;
        this.policy = policy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    Page<AppUser> list(int page, int size) {
        return users.findAll(PageRequest.of(page, size, Sort.by("id")));
    }

    @Transactional(readOnly = true)
    AppUser actor(Long actorId) {
        return users.findById(actorId).orElseThrow(UserAdminService::notAllowed);
    }

    void setEnabled(Long actorId, Long targetId, boolean enabled) {
        AppUser target = manageable(actorId, targetId);
        target.changeStatus(enabled ? AppUser.Status.ACTIVE : AppUser.Status.DISABLED);
        if (!enabled) {
            endSignInsAndLinks(target, actorId);
        }
    }

    /**
     * The row is kept and marked deleted. The email becomes free for a new account: to keep someone out,
     * disable the account instead.
     */
    void delete(Long actorId, Long targetId) {
        AppUser target = manageable(actorId, targetId);
        target.changeStatus(AppUser.Status.DELETED);
        endSignInsAndLinks(target, actorId);
        // Last: once the user is marked, the token queries no longer see this user or the user's rows.
        target.markDeleted(actorId, clock.instant());
    }

    void changeRole(Long actorId, Long targetId, Role newRole) {
        // Locks the owners, so that two of them cannot step down at the same moment.
        long activeOwners = users.findByRoleAndStatus(Role.OWNER, AppUser.Status.ACTIVE).size();
        AppUser actor = actor(actorId);
        AppUser target = existing(targetId);
        if (!policy.canChangeRole(actor, target, newRole, activeOwners)) {
            throw notAllowed();
        }
        if (target.getRole() != newRole) {
            target.changeRole(newRole);
            // The role is written into the access token, so old tokens must stop working.
            target.raiseTokenVersion();
            tokens.deleteByPurpose(target.getId(), UserToken.Purpose.REFRESH, actorId, clock.instant());
        }
    }

    private AppUser manageable(Long actorId, Long targetId) {
        AppUser actor = actor(actorId);
        AppUser target = existing(targetId);
        if (!policy.canManage(actor, target)) {
            throw notAllowed();
        }
        return target;
    }

    private AppUser existing(Long id) {
        return users.findById(id)
                .filter(user -> user.getStatus() != AppUser.Status.DELETED)
                .orElseThrow(() -> ApiError.notFound("user.unknown", "There is no such account."));
    }

    private void endSignInsAndLinks(AppUser user, Long by) {
        user.raiseTokenVersion();
        for (UserToken.Purpose purpose : UserToken.Purpose.values()) {
            tokens.deleteByPurpose(user.getId(), purpose, by, clock.instant());
        }
    }

    private static ApiError notAllowed() {
        return ApiError.forbidden("user.not_allowed", "You may not do this to that account.");
    }
}
