package org.dogworld.accounts;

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

    UserAdminService(AppUserRepository users, UserTokenRepository tokens, AccessPolicy policy) {
        this.users = users;
        this.tokens = tokens;
        this.policy = policy;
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
            endSignInsAndLinks(target);
        }
    }

    /** The row is kept, marked deleted, so the email cannot be registered again by someone else. */
    void delete(Long actorId, Long targetId) {
        AppUser target = manageable(actorId, targetId);
        target.changeStatus(AppUser.Status.DELETED);
        endSignInsAndLinks(target);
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
            tokens.deleteByPurpose(target.getId(), UserToken.Purpose.REFRESH);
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

    private void endSignInsAndLinks(AppUser user) {
        user.raiseTokenVersion();
        for (UserToken.Purpose purpose : UserToken.Purpose.values()) {
            tokens.deleteByPurpose(user.getId(), purpose);
        }
    }

    private static ApiError notAllowed() {
        return ApiError.forbidden("user.not_allowed", "You may not do this to that account.");
    }
}
