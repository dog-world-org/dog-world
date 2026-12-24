package org.dogworld.knowledge;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.ContentCache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * First aid guides, "Is it safe?" foods, breeds and the street dog law guide, as the public pages show them.
 * Only PUBLISHED rows are shown. On a development machine the setting dogworld.content.preview-in-review also
 * shows rows waiting for a vet, each marked so. A first aid guide can only be PUBLISHED with a vet's name and
 * date (the database refuses it otherwise).
 */
@Service
@Transactional(readOnly = true)
class KnowledgeService {

    record GuideSummary(String slug, String title, String summary, boolean urgent, List<String> signs,
            boolean vetReviewPending, boolean inReview) {
    }

    record Guide(String slug, String title, String summary, boolean urgent, List<String> signs,
            List<String> redFlags, List<String> steps, List<String> donts, String canWait,
            Sources.Reviewer reviewer, LocalDate lastReviewed, List<Sources.Source> sources,
            boolean vetReviewPending, boolean inReview) {
    }

    record Food(String slug, String name, List<String> aliases, String verdict, String why, String symptoms,
            String whatToDo, String guide, Sources.Reviewer reviewer, List<Sources.Source> sources,
            boolean inReview) {
    }

    record Range(Number min, Number max) {
    }

    record BreedSummary(String slug, String name, boolean indian, String size, String energy, String coat,
            String heat, boolean apartment, Range weightKg, Range lifespanYears, String tagline, String tone) {
    }

    record HealthItem(String kind, String name, String note) {
    }

    record BreedPage(String slug, String name, List<String> aliases, boolean indian, String size, String energy,
            String coat, String heat, boolean apartment, Range weightKg, Range lifespanYears, String origin,
            String tagline, String overview, List<HealthItem> health, String food, String care, String india,
            String tone, List<Photo> photos, Sources.Reviewer reviewer, List<Sources.Source> sources,
            boolean inReview) {
    }

    /** A breed photo for the public page: the picture's address, its description and who to credit. */
    record Photo(String url, String alt, String credit) {
    }

    record GuidePart(String id, String title, List<String> points, LocalDate lastReviewed,
            List<Sources.Source> sources) {
    }

    private final ArticleRepository articles;
    private final FoodItemRepository foods;
    private final BreedRepository breeds;
    private final ContentCache cache;
    private final Set<Article.Status> shown;

    KnowledgeService(ArticleRepository articles, FoodItemRepository foods, BreedRepository breeds, ContentCache cache,
            @Value("${dogworld.content.preview-in-review:false}") boolean previewInReview) {
        this.articles = articles;
        this.foods = foods;
        this.breeds = breeds;
        this.cache = cache;
        this.shown = previewInReview ? Set.of(Article.Status.PUBLISHED, Article.Status.IN_REVIEW)
                : Set.of(Article.Status.PUBLISHED);
    }

    /** Urgent guides first, then by position. */
    List<GuideSummary> firstAid() {
        return cache.get("first-aid", () -> articles
                .findByKindAndStatusInOrderByPositionAscTitleAsc(Article.Kind.FIRST_AID, shown).stream()
                .sorted((a, b) -> Boolean.compare(b.isUrgent(), a.isUrgent()))
                .map(a -> new GuideSummary(a.getSlug(), a.getTitle(), a.getSummary(), a.isUrgent(), a.getSigns(),
                        reviewer(a) == null, a.getStatus() != Article.Status.PUBLISHED))
                .toList());
    }

    Guide guide(String slug) {
        Article a = articles.findByKindAndSlugAndLocaleAndStatusIn(Article.Kind.FIRST_AID, slug, "en", shown)
                .orElseThrow(() -> ApiProblem.notFound("guide.unknown", "There is no such first aid guide."));
        Sources.Reviewer reviewer = reviewer(a);
        return new Guide(a.getSlug(), a.getTitle(), a.getSummary(), a.isUrgent(), a.getSigns(), a.getRedFlags(),
                a.getSteps(), a.getDonts(), a.getCanWait(), reviewer, a.getLastReviewed(),
                Sources.shown(a.getSources()), reviewer == null, a.getStatus() != Article.Status.PUBLISHED);
    }

    /** The whole list, A to Z. It is small (about 60), so the page filters it as the person types. */
    List<Food> foods() {
        return cache.get("foods", () -> foods.findByStatusInOrderByName(shown).stream()
                .map(f -> new Food(f.getSlug(), f.getName(), f.getAliases(), f.getVerdict().name(), f.getWhy(),
                        blankToNull(f.getSymptoms()), blankToNull(f.getWhatToDo()), f.getGuideSlug(),
                        Sources.reviewer(f.getReviewer(), f.getReviewedAt()), Sources.shown(f.getSources()),
                        f.getStatus() != Article.Status.PUBLISHED))
                .toList());
    }

    List<BreedSummary> breeds() {
        return cache.get("breeds", () -> breeds.findByStatusInOrderByPositionAscNameAsc(shown).stream()
                .map(b -> new BreedSummary(b.getSlug(), b.getName(), b.isIndian(), lower(b.getSize()),
                        lower(b.getEnergy()), lower(b.getCoat()), lower(b.getHeatTolerance()), b.isApartmentFit(),
                        range(b.getWeightKg()), range(b.getLifespanYears()), b.getTagline(), b.getTone()))
                .toList());
    }

    BreedPage breed(String slug) {
        Breed b = breeds.findBySlugAndStatusIn(slug, shown)
                .orElseThrow(() -> ApiProblem.notFound("breed.unknown", "There is no such breed page."));
        Map<String, String> tabs = b.getTabs();
        return new BreedPage(b.getSlug(), b.getName(), b.getAliases(), b.isIndian(), lower(b.getSize()),
                lower(b.getEnergy()), lower(b.getCoat()), lower(b.getHeatTolerance()), b.isApartmentFit(),
                range(b.getWeightKg()), range(b.getLifespanYears()), b.getOrigin(), b.getTagline(),
                tabs.getOrDefault("overview", ""),
                b.getHealthItems().stream().map(h -> new HealthItem(h.get("kind"), h.get("name"), h.get("note"))).toList(),
                tabs.getOrDefault("food", ""), tabs.getOrDefault("care", ""), tabs.getOrDefault("india", ""),
                b.getTone(), photos(b), Sources.reviewer(b.getReviewer(), b.getReviewedAt()), Sources.shown(b.getSources()),
                b.getStatus() != Article.Status.PUBLISHED);
    }

    /** The permission record stays in the admin panel; the page shows the picture and its credit. */
    private static List<Photo> photos(Breed b) {
        return b.getPhotos().stream()
                .filter(p -> p.get("media_id") instanceof Number)
                .map(p -> new Photo("/api/v1/media/public/" + ((Number) p.get("media_id")).longValue(),
                        String.valueOf(p.getOrDefault("alt", "")), String.valueOf(p.getOrDefault("credit", ""))))
                .toList();
    }

    /** Street dog law guide: one section per article, its body written as "- point" lines. */
    List<GuidePart> lawGuide() {
        return cache.get("law-guide", () -> articles
                .findByKindAndStatusInOrderByPositionAscTitleAsc(Article.Kind.LAW_GUIDE, shown).stream()
                .map(a -> new GuidePart(a.getSlug(), a.getTitle(), points(a.getBody()), a.getLastReviewed(),
                        Sources.shown(a.getSources())))
                .toList());
    }

    /** "- one\n- two" or plain paragraphs separated by blank lines both become a list of points. */
    static List<String> points(String body) {
        if (body == null || body.isBlank()) {
            return List.of();
        }
        boolean bullets = body.lines().anyMatch(line -> line.strip().startsWith("- "));
        if (bullets) {
            return body.lines().map(String::strip).filter(line -> line.startsWith("- "))
                    .map(line -> line.substring(2).strip()).filter(line -> !line.isEmpty()).toList();
        }
        return Arrays.stream(body.split("\n\\s*\n")).map(String::strip).filter(p -> !p.isEmpty()).toList();
    }

    private static Sources.Reviewer reviewer(Article a) {
        return Sources.reviewer(a.getReviewer(), a.getReviewedAt());
    }

    private static Range range(Map<String, Number> values) {
        return values == null || values.isEmpty() ? null : new Range(values.get("min"), values.get("max"));
    }

    private static String lower(Enum<?> value) {
        return value == null ? null : value.name().toLowerCase();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
