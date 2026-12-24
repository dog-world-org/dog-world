package org.dogworld.accounts;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Numbers for the admin dashboard. */
@Service
@Transactional(readOnly = true)
public class AccountStats {

    private final AppUserRepository users;
    private final SuggestionRepository suggestions;

    AccountStats(AppUserRepository users, SuggestionRepository suggestions) {
        this.users = users;
        this.suggestions = suggestions;
    }

    /** Accounts that are not deleted. */
    public long users() {
        return users.count();
    }

    public long openSuggestions() {
        return suggestions.countByStatus(Suggestion.Status.OPEN);
    }
}
