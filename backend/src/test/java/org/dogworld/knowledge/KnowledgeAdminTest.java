package org.dogworld.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.ContentCache;
import org.dogworld.shared.Media;
import org.dogworld.shared.Revisions;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

class KnowledgeAdminTest {

    private static final LocalDate DAY = LocalDate.parse("2026-12-24");
    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-24T10:00:00Z"), ZoneOffset.UTC);

    private final ArticleRepository articles = mock();
    private final FoodItemRepository foods = mock();
    private final BreedRepository breeds = mock();
    private final Revisions revisions = mock();
    private final ContentCache cache = mock();
    private final Media media = mock();
    private final KnowledgeAdmin admin = new KnowledgeAdmin(articles, foods, breeds, revisions, cache, media, NOW);

    private static final KnowledgeAdmin.BreedPhotoForm PHOTO_FORM = new KnowledgeAdmin.BreedPhotoForm(
            " A brown Indie resting ", "CUPA", "CUPA (Asha, adoptions)", LocalDate.parse("2026-12-20"),
            "Email of 20 Dec 2026 in the admin mailbox");

    private Breed storedBreed() {
        Breed breed = new Breed("indie", "Indie", Breed.Size.MEDIUM, Breed.Level.MEDIUM, Breed.Coat.SHORT,
                Breed.Level.HIGH);
        ReflectionTestUtils.setField(breed, "id", 3L);
        when(breeds.findById(3L)).thenReturn(Optional.of(breed));
        when(breeds.saveAndFlush(breed)).thenReturn(breed);
        return breed;
    }

    @Test
    void aBreedPhotoIsStoredForEveryoneWithItsPermissionRecord() {
        Breed breed = storedBreed();
        byte[] upload = {1, 2, 3};
        when(media.storePublicPhoto(upload, 1L)).thenReturn(41L);

        var photos = admin.addBreedPhoto(3L, upload, PHOTO_FORM, 1L);

        assertThat(photos).containsExactly(new KnowledgeAdmin.BreedPhoto(41L, "A brown Indie resting", "CUPA",
                "CUPA (Asha, adoptions)", "2026-12-20", "Email of 20 Dec 2026 in the admin mailbox",
                "2026-12-24T10:00:00Z"));
        assertThat(breed.getPhotos()).hasSize(1);
        verify(media, never()).storePhoto(any(), anyLong());
        verify(cache).clear();
    }

    @Test
    void aBreedCannotHaveMoreThanSixPhotosAndNothingIsStored() {
        Breed breed = storedBreed();
        for (long id = 1; id <= KnowledgeAdmin.MOST_BREED_PHOTOS; id++) {
            breed.addPhoto(Map.of("media_id", id), 1L);
        }

        assertThatThrownBy(() -> admin.addBreedPhoto(3L, new byte[] {1}, PHOTO_FORM, 1L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("photo.too_many"));
        verifyNoInteractions(media);
    }

    @Test
    void removingABreedPhotoTakesItOffThePageAndForgetsTheFile() {
        Breed breed = storedBreed();
        breed.addPhoto(Map.of("media_id", 41L, "alt", "a"), 1L);
        breed.addPhoto(Map.of("media_id", 42L, "alt", "b"), 1L);

        var left = admin.removeBreedPhoto(3L, 41L, 1L);

        assertThat(left).extracting(KnowledgeAdmin.BreedPhoto::mediaId).containsExactly(42L);
        verify(media).forget(41L, 1L);
    }

    @Test
    void removingAPhotoTheBreedDoesNotHaveAnswersNotFoundAndForgetsNothing() {
        storedBreed();

        assertThatThrownBy(() -> admin.removeBreedPhoto(3L, 99L, 1L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("photo.unknown"));
        verifyNoInteractions(media);
    }

    @Test
    void aFirstAidGuideCannotBePublishedWithoutAVetAndNothingIsSaved() {
        Article guide = new Article(Article.Kind.FIRST_AID, "poisoning", "Poisoning", "", DAY);
        ReflectionTestUtils.setField(guide, "id", 7L);
        when(articles.findById(7L)).thenReturn(Optional.of(guide));

        assertThatThrownBy(() -> admin.articleStatus(7L, Article.Status.PUBLISHED, 1L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("article.needs_vet"));

        assertThat(guide.getStatus()).isEqualTo(Article.Status.DRAFT);
        verify(articles, never()).saveAndFlush(any());
    }

    @Test
    void aSignedOffGuideIsPublishedWithARevisionAndTheCacheCleared() {
        Article guide = new Article(Article.Kind.FIRST_AID, "poisoning", "Poisoning", "", DAY);
        ReflectionTestUtils.setField(guide, "id", 7L);
        ReflectionTestUtils.setField(guide, "reviewer", Map.of("name", "Dr Rao"));
        ReflectionTestUtils.setField(guide, "reviewedAt", DAY);
        when(articles.findById(7L)).thenReturn(Optional.of(guide));
        when(articles.saveAndFlush(guide)).thenReturn(guide);

        var saved = admin.articleStatus(7L, Article.Status.PUBLISHED, 1L);

        assertThat(saved.status()).isEqualTo("PUBLISHED");
        verify(revisions).record(eq(Revisions.Target.ARTICLE), eq(7L), any(), eq(1L));
        verify(cache).clear();
    }

    @Test
    void savingAnArticleDropsUnsafeSourceLinksAndRecordsTheEditor() {
        when(articles.saveAndFlush(any())).thenAnswer(call -> {
            Article a = call.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 9L);
            return a;
        });
        var form = new KnowledgeAdmin.ArticleForm(Article.Kind.LAW_GUIDE, "feeders", "If you feed", null, false, "",
                "- Point", 10, List.of(), false, List.of(), List.of(), List.of(), "", Map.of(), null, DAY,
                List.of(Map.of("url", "javascript:alert(1)"), Map.of("url", "https://sci.gov.in/order.pdf")));

        var saved = admin.saveArticle(null, form, 3L);

        assertThat(saved.form().sources()).extracting(s -> s.get("url")).containsExactly("https://sci.gov.in/order.pdf");
        assertThat(saved.form().sources().getFirst().get("title")).isEqualTo("https://sci.gov.in/order.pdf");
        verify(revisions).record(eq(Revisions.Target.ARTICLE), eq(9L), any(), eq(3L));
    }

    @Test
    void aTakenSlugGives409() {
        when(foods.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("food_item_slug_idx"));
        var form = new KnowledgeAdmin.FoodForm("grapes", "Grapes", List.of(), FoodItem.Verdict.TOXIC, "Kidneys.", "",
                "", "poisoning", Map.of(), null, List.of());

        assertThatThrownBy(() -> admin.saveFood(null, form, 1L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("slug.taken"));
        verify(revisions, never()).record(any(), anyLong(), any(), any());
    }

    @Test
    void aBreedWhoseSmallestWeightIsAboveTheLargestIsRefused() {
        var form = new KnowledgeAdmin.BreedForm("indie", "Indie", List.of(), true, Breed.Size.MEDIUM,
                Breed.Level.MEDIUM, Breed.Coat.SHORT, Breed.Level.HIGH, true, 30, 15, 13, 16, "", "", Map.of(),
                List.of(), "#d6a574", 10, Map.of(), null, List.of());

        assertThatThrownBy(() -> admin.saveBreed(null, form, 1L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("breed.range"));
        verify(breeds, never()).saveAndFlush(any());
    }

    @Test
    void deletingOnlyMarksTheRowWithWhoAndWhen() {
        FoodItem food = new FoodItem("grapes", "Grapes", FoodItem.Verdict.TOXIC, "Kidneys.");
        when(foods.findById(4L)).thenReturn(Optional.of(food));

        admin.deleteFood(4L, 2L);

        assertThat(food.getDeletedAt()).isEqualTo(NOW.instant());
        assertThat(food.getDeletedBy()).isEqualTo(2L);
        verify(cache).clear();
    }


    @Test
    void recordingAVetReviewNamesTheVetAndThenTheGuideCanBePublished() {
        Article guide = new Article(Article.Kind.FIRST_AID, "poisoning", "Poisoning", "", DAY.minusDays(30));
        ReflectionTestUtils.setField(guide, "id", 7L);
        when(articles.findById(7L)).thenReturn(Optional.of(guide));
        when(articles.saveAndFlush(guide)).thenReturn(guide);

        var saved = admin.articleReview(7L, new KnowledgeAdmin.VetReview("Dr A. Rao", "KVC-1234", DAY), 2L);

        assertThat(saved.form().reviewer()).containsEntry("name", "Dr A. Rao")
                .containsEntry("registration_no", "KVC-1234");
        assertThat(saved.form().reviewedAt()).isEqualTo(DAY);
        assertThat(guide.getLastReviewed()).isEqualTo(DAY);
        assertThat(guide.getStatus()).isEqualTo(Article.Status.DRAFT);
        verify(revisions).record(eq(Revisions.Target.ARTICLE), eq(7L), any(), eq(2L));
        assertThat(admin.articleStatus(7L, Article.Status.PUBLISHED, 2L).status()).isEqualTo("PUBLISHED");
    }

    @Test
    void aReviewDatedInTheFutureIsRefusedAndNothingIsSaved() {
        Article guide = new Article(Article.Kind.FIRST_AID, "poisoning", "Poisoning", "", DAY);
        ReflectionTestUtils.setField(guide, "id", 7L);
        when(articles.findById(7L)).thenReturn(Optional.of(guide));

        assertThatThrownBy(() -> admin.articleReview(7L,
                new KnowledgeAdmin.VetReview("Dr A. Rao", null, DAY.plusDays(1)), 2L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("review.future"));
        assertThat(guide.getReviewer()).isEmpty();
        verify(articles, never()).saveAndFlush(any());
    }

    @Test
    void aFoodAndABreedTakeAVetReviewToo() {
        FoodItem food = new FoodItem("grapes", "Grapes", FoodItem.Verdict.TOXIC, "Kidney failure.");
        ReflectionTestUtils.setField(food, "id", 3L);
        when(foods.findById(3L)).thenReturn(Optional.of(food));
        when(foods.saveAndFlush(food)).thenReturn(food);
        Breed breed = new Breed("indie", "Indie", Breed.Size.MEDIUM, Breed.Level.MEDIUM, Breed.Coat.SHORT,
                Breed.Level.HIGH);
        ReflectionTestUtils.setField(breed, "id", 4L);
        when(breeds.findById(4L)).thenReturn(Optional.of(breed));
        when(breeds.saveAndFlush(breed)).thenReturn(breed);

        var review = new KnowledgeAdmin.VetReview("Dr B. Shah", " ", DAY);
        var savedFood = admin.foodReview(3L, review, 2L);
        var savedBreed = admin.breedReview(4L, review, 2L);

        assertThat(savedFood.form().reviewer()).isEqualTo(Map.of("name", "Dr B. Shah"));
        assertThat(savedFood.form().reviewedAt()).isEqualTo(DAY);
        assertThat(savedBreed.form().reviewer()).isEqualTo(Map.of("name", "Dr B. Shah"));
        verify(revisions).record(eq(Revisions.Target.FOOD), eq(3L), any(), eq(2L));
        verify(revisions).record(eq(Revisions.Target.BREED), eq(4L), any(), eq(2L));
    }
}
