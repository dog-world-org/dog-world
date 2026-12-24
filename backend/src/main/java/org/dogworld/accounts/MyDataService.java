package org.dogworld.accounts;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.dogworld.healthcard.HealthCard;
import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.PageOf;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A person's own data beyond sign-in: saved items, suggestions, "download my data" and "delete my account"
 * (DPDP Act 2023: access and erasure). Also the admin side of suggestions.
 */
@Service
@Transactional
class MyDataService {

    static final int MOST_SAVED = 200;

    record SavedItem(@NotNull @Pattern(regexp = "FIRST_AID|FOOD|BREED|PLACE|ARTICLE") String type,
            @NotNull @Pattern(regexp = "[a-z0-9-]{1,80}") String slug, @Size(max = 160) String title) {
    }

    record SuggestionForm(@NotNull Suggestion.Target targetType, Long targetId,
            @Size(max = 200) String targetLabel, @NotNull @Size(min = 5, max = 2000) String message) {
    }

    record SuggestionView(long id, String targetType, Long targetId, String targetLabel, String message,
            String status, String reviewerNote, Instant createdAt, Instant reviewedAt) {

        static SuggestionView of(Suggestion s) {
            return new SuggestionView(s.getId(), s.getTargetType().name(), s.getTargetId(), s.getTargetLabel(),
                    s.getMessage(), s.getStatus().name(), s.getReviewerNote(), s.getCreatedAt(), s.getReviewedAt());
        }
    }

    /** For the admin queue: who sent it is shown by display name only. */
    record QueueItem(SuggestionView suggestion, String from) {
    }

    record Account(String email, String displayName, String role, Instant createdAt, Instant emailVerifiedAt,
            Instant lastLoginAt, String privacyNoticeVersion, Instant privacyAcceptedAt) {
    }

    record Export(Instant exportedAt, Account account, List<Map<String, String>> savedItems,
            List<HealthCard.DogView> dogs, List<SuggestionView> suggestions) {
    }

    private final AppUserRepository users;
    private final UserTokenRepository tokens;
    private final SuggestionRepository suggestions;
    private final HealthCard healthCards;
    private final PasswordEncoder passwords;
    private final Clock clock;

    MyDataService(AppUserRepository users, UserTokenRepository tokens, SuggestionRepository suggestions,
            HealthCard healthCards, PasswordEncoder passwords, Clock clock) {
        this.users = users;
        this.tokens = tokens;
        this.suggestions = suggestions;
        this.healthCards = healthCards;
        this.passwords = passwords;
        this.clock = clock;
    }

    // Saved items -----------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    List<Map<String, String>> saved(long userId) {
        return user(userId).getSavedItems();
    }

    /**
     * Replaces the whole list. The same page saved twice is kept once (the first time), and the order is kept.
     * The title is only for showing the list; pages are found by type and slug.
     */
    List<Map<String, String>> changeSaved(long userId, List<SavedItem> items) {
        if (items.size() > MOST_SAVED) {
            throw ApiProblem.badRequest("saved.too_many", "You can save up to " + MOST_SAVED + " items.");
        }
        Map<String, Map<String, String>> unique = new LinkedHashMap<>();
        for (SavedItem item : items) {
            String title = item.title() == null ? "" : item.title().strip();
            unique.putIfAbsent(item.type() + "/" + item.slug(), title.isEmpty()
                    ? Map.of("type", item.type(), "slug", item.slug())
                    : Map.of("type", item.type(), "slug", item.slug(), "title", title));
        }
        AppUser user = user(userId);
        user.changeSavedItems(List.copyOf(unique.values()));
        return user.getSavedItems();
    }

    // Suggestions -----------------------------------------------------------------------------------------

    SuggestionView suggest(long userId, SuggestionForm form) {
        if (!user(userId).isEmailVerified()) {
            throw ApiProblem.forbidden("email.unverified", "Please confirm your email address first.");
        }
        Suggestion saved = suggestions.save(new Suggestion(userId, form.targetType(), form.targetId(),
                form.targetLabel() == null ? "" : form.targetLabel().strip(), form.message().strip()));
        return SuggestionView.of(saved);
    }

    @Transactional(readOnly = true)
    List<SuggestionView> mySuggestions(long userId) {
        return suggestions.findByUserIdOrderByCreatedAtDesc(userId).stream().map(SuggestionView::of).toList();
    }

    @Transactional(readOnly = true)
    PageOf<QueueItem> queue(Suggestion.Status status, int page, int size) {
        return PageOf.of(suggestions.findByStatus(status, PageOf.request(page, size, Sort.by("createdAt"))),
                s -> new QueueItem(SuggestionView.of(s),
                        users.findById(s.getUserId()).map(AppUser::getDisplayName).orElse("Deleted user")));
    }

    @Transactional(readOnly = true)
    long openSuggestions() {
        return suggestions.countByStatus(Suggestion.Status.OPEN);
    }

    SuggestionView review(long suggestionId, Suggestion.Status status, String note, long reviewerId) {
        if (status == Suggestion.Status.OPEN) {
            throw ApiProblem.badRequest("suggestion.status", "Choose accept or reject.");
        }
        Suggestion suggestion = suggestions.findById(suggestionId)
                .orElseThrow(() -> ApiProblem.notFound("suggestion.unknown", "There is no such suggestion."));
        suggestion.review(status, note == null || note.isBlank() ? null : note.strip(), reviewerId, clock.instant());
        return SuggestionView.of(suggestion);
    }

    // Download and delete ---------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    Export export(long userId) {
        AppUser user = user(userId);
        Account account = new Account(user.getEmail(), user.getDisplayName(), user.getRole().name(),
                user.getCreatedAt(), user.getEmailVerifiedAt(), user.getLastLoginAt(), user.getPrivacyNoticeVersion(),
                user.getPrivacyAcceptedAt());
        return new Export(clock.instant(), account, user.getSavedItems(), healthCards.export(userId),
                mySuggestions(userId));
    }

    /**
     * Deletes the caller's own account after checking the password. An OWNER cannot do this here: an OWNER is
     * removed only by a direct database change (Plan.md, decision 2026-12-13). The person's rows go first, the
     * account last, all in one transaction.
     */
    void deleteAccount(long userId, String password) {
        AppUser user = user(userId);
        if (password == null || !passwords.matches(password, user.getPasswordHash())) {
            throw ApiProblem.badRequest("password.wrong", "The password is not right.");
        }
        if (user.getRole() == Role.OWNER) {
            throw ApiProblem.forbidden("owner.cannot_delete", "An OWNER account cannot be deleted from the site.");
        }
        Instant now = clock.instant();
        healthCards.eraseAll(userId, now);
        for (UserToken.Purpose purpose : UserToken.Purpose.values()) {
            tokens.deleteByPurpose(userId, purpose, userId, now);
        }
        // A random hash that no password matches.
        user.anonymise(passwords.encode(java.util.UUID.randomUUID() + "-" + java.util.UUID.randomUUID()));
        user.markDeleted(userId, now);
    }

    private AppUser user(long userId) {
        return users.findById(userId)
                .orElseThrow(() -> ApiProblem.notFound("user.unknown", "There is no such account."));
    }
}
