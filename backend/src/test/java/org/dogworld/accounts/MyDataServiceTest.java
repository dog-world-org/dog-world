package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.dogworld.healthcard.HealthCard;
import org.dogworld.shared.ApiProblem;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class MyDataServiceTest {

    private final AppUserRepository users = mock();
    private final UserTokenRepository tokens = mock();
    private final SuggestionRepository suggestions = mock();
    private final HealthCard healthCards = mock();
    private final PasswordEncoder passwords = mock();
    private final MyDataService myData = new MyDataService(users, tokens, suggestions, healthCards, passwords,
            TestData.CLOCK);

    @Test
    void savedItemsKeepTheirOrderAndDropDuplicates() {
        AppUser user = existing(Role.USER);

        var saved = myData.changeSaved(1L, List.of(
                new MyDataService.SavedItem("FIRST_AID", "poisoning", " Poisoning "),
                new MyDataService.SavedItem("BREED", "indie", null),
                new MyDataService.SavedItem("FIRST_AID", "poisoning", "Poisoning again")));

        assertThat(saved).containsExactly(Map.of("type", "FIRST_AID", "slug", "poisoning", "title", "Poisoning"),
                Map.of("type", "BREED", "slug", "indie"));
        assertThat(user.getSavedItems()).hasSize(2);
    }

    @Test
    void moreThanTheLimitOfSavedItemsIsRefused() {
        existing(Role.USER);
        var tooMany = Collections.nCopies(MyDataService.MOST_SAVED + 1, new MyDataService.SavedItem("FOOD", "grapes", "Grapes"));

        assertThatThrownBy(() -> myData.changeSaved(1L, tooMany))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("saved.too_many"));
    }

    @Test
    void aSuggestionNeedsAConfirmedEmail() {
        existing(Role.USER);

        assertThatThrownBy(() -> myData.suggest(1L, form()))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("email.unverified"));
        verify(suggestions, never()).save(any());
    }

    @Test
    void aConfirmedUsersSuggestionIsSavedAsOpenWithTheirId() {
        AppUser user = existing(Role.USER);
        user.markEmailVerified(TestData.NOW);
        when(suggestions.save(any())).thenAnswer(call -> {
            Suggestion saved = call.getArgument(0);
            org.springframework.test.util.ReflectionTestUtils.setField(saved, "id", 3L);
            return saved;
        });

        var view = myData.suggest(1L, form());

        assertThat(view.status()).isEqualTo("OPEN");
        assertThat(view.message()).isEqualTo("The second number no longer works.");
        verify(suggestions).save(org.mockito.ArgumentMatchers.argThat(s -> s.getUserId() == 1L));
    }

    @Test
    void reviewingMustAcceptOrReject() {
        assertThatThrownBy(() -> myData.review(3L, Suggestion.Status.OPEN, null, 1L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("suggestion.status"));
    }

    @Test
    void aWrongPasswordDeletesNothing() {
        existing(Role.USER);
        when(passwords.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> myData.deleteAccount(1L, "wrong"))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("password.wrong"));
        verifyNoInteractions(healthCards, tokens);
    }

    @Test
    void anOwnerCannotDeleteTheirAccountFromTheSite() {
        existing(Role.OWNER);
        when(passwords.matches("right", "hash")).thenReturn(true);

        assertThatThrownBy(() -> myData.deleteAccount(1L, "right"))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("owner.cannot_delete"));
        verifyNoInteractions(healthCards, tokens);
    }

    @Test
    void deletingAnAccountErasesDogsThenSignInsThenAnonymisesTheUserLast() {
        AppUser user = existing(Role.USER);
        user.changeSavedItems(List.of(Map.of("type", "FOOD", "slug", "grapes")));
        when(passwords.matches("right", "hash")).thenReturn(true);
        when(passwords.encode(any())).thenReturn("random-hash");

        myData.deleteAccount(1L, "right");

        var order = inOrder(healthCards, tokens);
        order.verify(healthCards).eraseAll(1L, TestData.NOW);
        order.verify(tokens).deleteByPurpose(eq(1L), eq(UserToken.Purpose.REFRESH), eq(1L), eq(TestData.NOW));
        assertThat(user.getEmail()).isEqualTo("deleted-1@deleted.invalid");
        assertThat(user.getDisplayName()).isEqualTo("Deleted user");
        assertThat(user.getPasswordHash()).isEqualTo("random-hash");
        assertThat(user.getSavedItems()).isEmpty();
        assertThat(user.getStatus()).isEqualTo(AppUser.Status.DELETED);
        assertThat(user.getDeletedAt()).isEqualTo(TestData.NOW);
        assertThat(user.getDeletedBy()).isEqualTo(1L);
    }

    @Test
    void theExportHoldsTheAccountDogsSavedItemsAndSuggestions() {
        AppUser user = existing(Role.USER);
        user.changeSavedItems(List.of(Map.of("type", "BREED", "slug", "indie")));
        when(healthCards.export(1L)).thenReturn(List.of());
        when(suggestions.findByUserIdOrderByCreatedAtDesc(anyLong())).thenReturn(List.of());

        var export = myData.export(1L);

        assertThat(export.account().email()).isEqualTo(TestData.EMAIL);
        assertThat(export.savedItems()).containsExactly(Map.of("type", "BREED", "slug", "indie"));
        assertThat(export.exportedAt()).isEqualTo(TestData.NOW);
        verify(healthCards).export(1L);
    }

    private AppUser existing(Role role) {
        AppUser user = TestData.user(1L, role, "hash");
        when(users.findById(1L)).thenReturn(Optional.of(user));
        return user;
    }

    private static MyDataService.SuggestionForm form() {
        return new MyDataService.SuggestionForm(Suggestion.Target.PLACE, 12L, "Cessna", "The second number no longer works.");
    }
}
