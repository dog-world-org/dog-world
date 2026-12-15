package org.dogworld.accounts;

import org.springframework.stereotype.Component;

/**
 * Who may do what to whose account. The one place for these rules.
 *
 * <ul>
 * <li>ADMIN manages USER accounts only: never an OWNER, never another ADMIN, and no roles.</li>
 * <li>OWNER manages ADMIN and USER accounts, and may make any of them an OWNER, but can never change,
 * disable or delete another OWNER.</li>
 * <li>Nobody disables or deletes their own account here. An OWNER may step down only while another active
 * OWNER remains.</li>
 * </ul>
 */
@Component
class AccessPolicy {

    /** Disable, enable or delete the target. */
    boolean canManage(AppUser actor, AppUser target) {
        if (!actor.isActive() || actor.getId().equals(target.getId())) {
            return false;
        }
        return switch (actor.getRole()) {
            case OWNER -> target.getRole() != Role.OWNER;
            case ADMIN -> target.getRole() == Role.USER;
            case USER -> false;
        };
    }

    /** activeOwners counts the OWNER accounts that can sign in, the actor included. */
    boolean canChangeRole(AppUser actor, AppUser target, Role newRole, long activeOwners) {
        if (!actor.isActive() || actor.getRole() != Role.OWNER) {
            return false;
        }
        if (actor.getId().equals(target.getId())) {
            return newRole != Role.OWNER && activeOwners > 1;
        }
        return target.getRole() != Role.OWNER;
    }
}
