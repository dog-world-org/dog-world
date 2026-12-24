package org.dogworld.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.ContentCache;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class KnowledgeServiceTest {

    private static final LocalDate DAY = LocalDate.parse("2026-12-24");
    private static final Set<Article.Status> PUBLISHED = Set.of(Article.Status.PUBLISHED);
    private static final Set<Article.Status> WITH_REVIEW = Set.of(Article.Status.PUBLISHED, Article.Status.IN_REVIEW);

    private final ArticleRepository articles = mock();
    private final FoodItemRepository foods = mock();
    private final BreedRepository breeds = mock();
    private final ContentCache cache = new ContentCache(Duration.ofMinutes(10),
            Clock.fixed(Instant.parse("2026-12-24T10:00:00Z"), ZoneOffset.UTC));

    private KnowledgeService service(boolean preview) {
        return new KnowledgeService(articles, foods, breeds, cache, preview);
    }

    @Test
    void onLiveSitesOnlyPublishedGuidesAreAskedFor() {
        when(articles.findByKindAndStatusInOrderByPositionAscTitleAsc(Article.Kind.FIRST_AID, PUBLISHED)).thenReturn(List.of());

        assertThat(service(false).firstAid()).isEmpty();

        verify(articles).findByKindAndStatusInOrderByPositionAscTitleAsc(Article.Kind.FIRST_AID, PUBLISHED);
    }

    @Test
    void previewShowsGuidesWaitingForAVetMarkedAsInReviewAndVetPending() {
        Article guide = guide("poisoning", Article.Status.IN_REVIEW, true);
        when(articles.findByKindAndStatusInOrderByPositionAscTitleAsc(Article.Kind.FIRST_AID, WITH_REVIEW))
                .thenReturn(List.of(guide));

        var list = service(true).firstAid();

        assertThat(list).singleElement().satisfies(g -> {
            assertThat(g.inReview()).isTrue();
            assertThat(g.vetReviewPending()).isTrue();
            assertThat(g.urgent()).isTrue();
        });
    }

    @Test
    void urgentGuidesComeFirstWhateverTheirPosition() {
        Article calm = guide("ticks", Article.Status.PUBLISHED, false);
        Article urgent = guide("heatstroke", Article.Status.PUBLISHED, true);
        when(articles.findByKindAndStatusInOrderByPositionAscTitleAsc(any(), any())).thenReturn(List.of(calm, urgent));

        assertThat(service(false).firstAid()).extracting(KnowledgeService.GuideSummary::slug)
                .containsExactly("heatstroke", "ticks");
    }

    @Test
    void aGuideWithVetNameAndDateShowsTheReviewerAndUnsafeSourcesAreDropped() {
        Article guide = guide("bleeding", Article.Status.PUBLISHED, true);
        ReflectionTestUtils.setField(guide, "reviewer", Map.of("name", "Dr A. Rao", "registration_no", "KVC 123"));
        ReflectionTestUtils.setField(guide, "reviewedAt", DAY);
        ReflectionTestUtils.setField(guide, "sources", List.of(
                Map.of("url", "https://vet.example.org", "title", "Vet page", "date", "2026-12-20"),
                Map.of("url", "javascript:alert(1)", "title", "Bad", "date", "")));
        when(articles.findByKindAndSlugAndLocaleAndStatusIn(Article.Kind.FIRST_AID, "bleeding", "en", PUBLISHED))
                .thenReturn(Optional.of(guide));

        var page = service(false).guide("bleeding");

        assertThat(page.vetReviewPending()).isFalse();
        assertThat(page.reviewer().name()).isEqualTo("Dr A. Rao");
        assertThat(page.reviewer().registrationNo()).isEqualTo("KVC 123");
        assertThat(page.sources()).extracting(Sources.Source::url).containsExactly("https://vet.example.org");
    }

    @Test
    void anUnknownOrUnpublishedGuideIs404() {
        when(articles.findByKindAndSlugAndLocaleAndStatusIn(any(), anyString(), anyString(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service(false).guide("nope"))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("guide.unknown"));
    }

    @Test
    void listsAreReadFromTheDatabaseOnceAndThenFromMemory() {
        when(foods.findByStatusInOrderByName(PUBLISHED)).thenReturn(List.of(food("grapes")));
        KnowledgeService service = service(false);

        service.foods();
        service.foods();

        verify(foods, times(1)).findByStatusInOrderByName(PUBLISHED);
    }

    @Test
    void aFoodShowsItsVerdictGuideAndPendingReviewWhenNoVetSignedIt() {
        when(foods.findByStatusInOrderByName(PUBLISHED)).thenReturn(List.of(food("grapes")));

        var food = service(false).foods().getFirst();

        assertThat(food.verdict()).isEqualTo("TOXIC");
        assertThat(food.guide()).isEqualTo("poisoning");
        assertThat(food.reviewer()).isNull();
        assertThat(food.whatToDo()).isNull();
    }

    @Test
    void aBreedWithUnknownWeightOrLifespanGivesNullNotAnError() {
        Breed kombai = new Breed("kombai", "Kombai", Breed.Size.LARGE, Breed.Level.HIGH, Breed.Coat.SHORT, Breed.Level.HIGH);
        when(breeds.findBySlugAndStatusIn("kombai", PUBLISHED)).thenReturn(Optional.of(kombai));

        var page = service(false).breed("kombai");

        assertThat(page.weightKg()).isNull();
        assertThat(page.lifespanYears()).isNull();
        assertThat(page.size()).isEqualTo("large");
        assertThat(page.overview()).isEmpty();
    }

    @Test
    void aBreedPageShowsEachPhotoWithItsCreditButNeverThePermissionRecord() {
        Breed indie = new Breed("indie", "Indie", Breed.Size.MEDIUM, Breed.Level.HIGH, Breed.Coat.SHORT, Breed.Level.HIGH);
        indie.addPhoto(Map.of("media_id", 41L, "alt", "A brown Indie resting", "credit", "CUPA",
                "permission", Map.of("given_by", "CUPA (Asha)", "given_on", "2026-12-20", "kept_at", "email")), 1L);
        when(breeds.findBySlugAndStatusIn("indie", PUBLISHED)).thenReturn(Optional.of(indie));

        var page = service(false).breed("indie");

        assertThat(page.photos()).containsExactly(
                new KnowledgeService.Photo("/api/v1/media/public/41", "A brown Indie resting", "CUPA"));
    }

    @Test
    void lawGuideBulletLinesBecomePointsAndPlainTextBecomesParagraphs() {
        assertThat(KnowledgeService.points("- Feed at set spots.\n-   Keep it clean.\n\nnot a point"))
                .containsExactly("Feed at set spots.", "Keep it clean.");
        assertThat(KnowledgeService.points("One.\n\nTwo.")).containsExactly("One.", "Two.");
        assertThat(KnowledgeService.points("  ")).isEmpty();
    }

    @Test
    void lawGuideShowsOnlyPublishedSections() {
        Article part = new Article(Article.Kind.LAW_GUIDE, "feeders", "If you feed", "- One\n- Two", DAY);
        when(articles.findByKindAndStatusInOrderByPositionAscTitleAsc(eq(Article.Kind.LAW_GUIDE), eq(PUBLISHED)))
                .thenReturn(List.of(part));

        assertThat(service(false).lawGuide()).singleElement()
                .satisfies(p -> assertThat(p.points()).containsExactly("One", "Two"));
    }

    private static Article guide(String slug, Article.Status status, boolean urgent) {
        Article article = new Article(Article.Kind.FIRST_AID, slug, slug, "", DAY);
        ReflectionTestUtils.setField(article, "status", status);
        ReflectionTestUtils.setField(article, "urgent", urgent);
        return article;
    }

    private static FoodItem food(String slug) {
        FoodItem food = new FoodItem(slug, "Grapes", FoodItem.Verdict.TOXIC, "Can damage the kidneys.");
        ReflectionTestUtils.setField(food, "status", Article.Status.PUBLISHED);
        ReflectionTestUtils.setField(food, "guideSlug", "poisoning");
        return food;
    }
}
