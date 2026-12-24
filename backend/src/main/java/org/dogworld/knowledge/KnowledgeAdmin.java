package org.dogworld.knowledge;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.ContentCache;
import org.dogworld.shared.Media;
import org.dogworld.shared.PageOf;
import org.dogworld.shared.Revisions;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What OWNERs and ADMINs do to articles, foods and breeds in the admin panel: list, read, create, edit, change
 * status and delete (soft). Every save keeps a revision and clears the public cache.
 */
@Service
@Transactional
public class KnowledgeAdmin {

    static final String SLUG = "[a-z0-9]+(-[a-z0-9]+)*";

    public record Row(long id, String kind, String slug, String title, String status, boolean vetReviewPending,
            Instant updatedAt) {
    }

    public record ArticleForm(
            @NotNull Article.Kind kind,
            @NotBlank @Size(max = 80) @Pattern(regexp = SLUG) String slug,
            @NotBlank @Size(max = 200) String title,
            @Pattern(regexp = "RESCUE|STERILISATION|FEEDING|NEIGHBOURS") String topic,
            boolean needsVet,
            @Size(max = 1000) String summary,
            @Size(max = 20000) String body,
            @PositiveOrZero int position,
            @NotNull @Size(max = 40) List<@NotBlank @Size(max = 60) String> signs,
            boolean urgent,
            @NotNull @Size(max = 20) List<@NotBlank @Size(max = 500) String> redFlags,
            @NotNull @Size(max = 30) List<@NotBlank @Size(max = 1000) String> steps,
            @NotNull @Size(max = 20) List<@NotBlank @Size(max = 1000) String> donts,
            @Size(max = 1000) String canWait,
            Map<String, Object> reviewer,
            LocalDate reviewedAt,
            @NotNull LocalDate lastReviewed,
            @NotNull @Size(max = 30) List<Map<String, String>> sources) {
    }

    public record FoodForm(
            @NotBlank @Size(max = 80) @Pattern(regexp = SLUG) String slug,
            @NotBlank @Size(max = 120) String name,
            @NotNull @Size(max = 30) List<@NotBlank @Size(max = 60) String> aliases,
            @NotNull FoodItem.Verdict verdict,
            @NotBlank @Size(max = 2000) String why,
            @Size(max = 2000) String symptoms,
            @Size(max = 2000) String whatToDo,
            @Size(max = 80) String guideSlug,
            Map<String, Object> reviewer,
            LocalDate reviewedAt,
            @NotNull @Size(max = 30) List<Map<String, String>> sources) {
    }

    public record BreedForm(
            @NotBlank @Size(max = 80) @Pattern(regexp = SLUG) String slug,
            @NotBlank @Size(max = 120) String name,
            @NotNull @Size(max = 20) List<@NotBlank @Size(max = 80) String> aliases,
            boolean indian,
            @NotNull Breed.Size size,
            @NotNull Breed.Level energy,
            @NotNull Breed.Coat coat,
            @NotNull Breed.Level heatTolerance,
            boolean apartmentFit,
            @Min(1) @Max(120) double weightKgMin,
            @Min(1) @Max(120) double weightKgMax,
            @Min(1) @Max(30) int lifespanMin,
            @Min(1) @Max(30) int lifespanMax,
            @Size(max = 200) String origin,
            @Size(max = 300) String tagline,
            @NotNull Map<String, @Size(max = 10000) String> tabs,
            @NotNull @Size(max = 40) List<Map<String, String>> healthItems,
            @Pattern(regexp = "#[0-9a-fA-F]{6}") String tone,
            @PositiveOrZero int position,
            Map<String, Object> reviewer,
            LocalDate reviewedAt,
            @NotNull @Size(max = 30) List<Map<String, String>> sources) {
    }

    public record Saved<F>(long id, String status, F form) {
    }

    /**
     * A breed photo from a partner NGO (Rishi, 2026-12-24: only with written permission, recorded for each
     * photo). keptAt says where the written permission is kept, for example "email of 24 Dec 2026 in the
     * admin mailbox".
     */
    public record BreedPhotoForm(
            @NotBlank @Size(max = 200) String alt,
            @NotBlank @Size(max = 120) String credit,
            @NotBlank @Size(max = 120) String givenBy,
            @NotNull @PastOrPresent LocalDate givenOn,
            @NotBlank @Size(max = 300) String keptAt) {
    }

    /** A breed photo as the admin panel shows it, with its permission record. */
    public record BreedPhoto(long mediaId, String alt, String credit, String givenBy, String givenOn,
            String keptAt, String addedAt) {
    }

    static final int MOST_BREED_PHOTOS = 6;

    /** What an admin types in after a vet has read a guide, food or breed (Plan.md, 2026-12-24). */
    public record VetReview(@NotBlank @Size(max = 120) String name, @Size(max = 40) String registrationNo,
            @NotNull LocalDate reviewedAt) {
    }

    private final ArticleRepository articles;
    private final FoodItemRepository foods;
    private final BreedRepository breeds;
    private final Revisions revisions;
    private final ContentCache cache;
    private final Media media;
    private final Clock clock;

    KnowledgeAdmin(ArticleRepository articles, FoodItemRepository foods, BreedRepository breeds, Revisions revisions,
            ContentCache cache, Media media, Clock clock) {
        this.clock = clock;
        this.media = media;
        this.articles = articles;
        this.foods = foods;
        this.breeds = breeds;
        this.revisions = revisions;
        this.cache = cache;
    }

    /** First aid guides still waiting for a vet: a number on the admin dashboard. */
    @Transactional(readOnly = true)
    public long firstAidWaitingForVet() {
        return articles.countByKindAndReviewedAtIsNull(Article.Kind.FIRST_AID);
    }

    // Articles --------------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageOf<Row> articles(List<Article.Kind> kinds, String query, int page, int size) {
        List<Article.Kind> which = kinds == null || kinds.isEmpty() ? List.of(Article.Kind.values()) : kinds;
        return PageOf.of(articles.findByKindInAndTitleContainingIgnoreCase(which, query == null ? "" : query.strip(),
                PageOf.request(page, size, Sort.by("kind", "position", "title"))), a -> new Row(a.getId(),
                a.getKind().name(), a.getSlug(), a.getTitle(), a.getStatus().name(),
                (a.getKind() == Article.Kind.FIRST_AID || a.isNeedsVet())
                        && Sources.reviewer(a.getReviewer(), a.getReviewedAt()) == null,
                a.getUpdatedAt()));
    }

    @Transactional(readOnly = true)
    public Saved<ArticleForm> article(long id) {
        Article a = findArticle(id);
        return new Saved<>(id, a.getStatus().name(), articleForm(a));
    }

    public Saved<ArticleForm> saveArticle(Long id, ArticleForm form, long by) {
        Article article = id == null ? new Article(form.kind(), form.slug(), form.title(), "", form.lastReviewed())
                : findArticle(id);
        article.apply(form, by);
        return savedArticle(article, by);
    }

    public Saved<ArticleForm> articleStatus(long id, Article.Status status, long by) {
        Article article = findArticle(id);
        if (status == Article.Status.PUBLISHED && article.getKind() == Article.Kind.FIRST_AID
                && Sources.reviewer(article.getReviewer(), article.getReviewedAt()) == null) {
            throw ApiProblem.badRequest("article.needs_vet",
                    "A first aid guide is published only with a vet's name and review date.");
        }
        article.changeStatus(status, by);
        return savedArticle(article, by);
    }

    public Saved<ArticleForm> articleReview(long id, VetReview review, long by) {
        Article article = findArticle(id);
        article.recordReview(reviewer(review), review.reviewedAt(), by);
        return savedArticle(article, by);
    }

    public void deleteArticle(long id, long by) {
        findArticle(id).markDeleted(by, clock.instant());
        cache.clear();
    }

    private Saved<ArticleForm> savedArticle(Article article, long by) {
        Article saved = save(() -> articles.saveAndFlush(article));
        ArticleForm form = articleForm(saved);
        revisions.record(Revisions.Target.ARTICLE, saved.getId(), new Saved<>(saved.getId(), saved.getStatus().name(), form), by);
        cache.clear();
        return new Saved<>(saved.getId(), saved.getStatus().name(), form);
    }

    private Article findArticle(long id) {
        return articles.findById(id).orElseThrow(() -> ApiProblem.notFound("article.unknown", "There is no such article."));
    }

    private static ArticleForm articleForm(Article a) {
        return new ArticleForm(a.getKind(), a.getSlug(), a.getTitle(), a.getTopic(), a.isNeedsVet(), a.getSummary(),
                a.getBody(), a.getPosition(), a.getSigns(), a.isUrgent(), a.getRedFlags(), a.getSteps(), a.getDonts(),
                a.getCanWait(), a.getReviewer(), a.getReviewedAt(), a.getLastReviewed(), a.getSources());
    }

    // Foods -----------------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageOf<Row> foods(String query, int page, int size) {
        return PageOf.of(foods.findByNameContainingIgnoreCase(query == null ? "" : query.strip(),
                PageOf.request(page, size, Sort.by("name"))), f -> new Row(f.getId(), f.getVerdict().name(),
                f.getSlug(), f.getName(), f.getStatus().name(),
                Sources.reviewer(f.getReviewer(), f.getReviewedAt()) == null, f.getUpdatedAt()));
    }

    @Transactional(readOnly = true)
    public Saved<FoodForm> food(long id) {
        FoodItem f = findFood(id);
        return new Saved<>(id, f.getStatus().name(), foodForm(f));
    }

    public Saved<FoodForm> saveFood(Long id, FoodForm form, long by) {
        FoodItem food = id == null ? new FoodItem(form.slug(), form.name(), form.verdict(), form.why()) : findFood(id);
        food.apply(form, by);
        return savedFood(food, by);
    }

    public Saved<FoodForm> foodStatus(long id, Article.Status status, long by) {
        FoodItem food = findFood(id);
        food.changeStatus(status, by);
        return savedFood(food, by);
    }

    public Saved<FoodForm> foodReview(long id, VetReview review, long by) {
        FoodItem food = findFood(id);
        food.recordReview(reviewer(review), review.reviewedAt(), by);
        return savedFood(food, by);
    }

    public void deleteFood(long id, long by) {
        findFood(id).markDeleted(by, clock.instant());
        cache.clear();
    }

    private Saved<FoodForm> savedFood(FoodItem food, long by) {
        FoodItem saved = save(() -> foods.saveAndFlush(food));
        Saved<FoodForm> result = new Saved<>(saved.getId(), saved.getStatus().name(), foodForm(saved));
        revisions.record(Revisions.Target.FOOD, saved.getId(), result, by);
        cache.clear();
        return result;
    }

    private FoodItem findFood(long id) {
        return foods.findById(id).orElseThrow(() -> ApiProblem.notFound("food.unknown", "There is no such food."));
    }

    private static FoodForm foodForm(FoodItem f) {
        return new FoodForm(f.getSlug(), f.getName(), f.getAliases(), f.getVerdict(), f.getWhy(), f.getSymptoms(),
                f.getWhatToDo(), f.getGuideSlug(), f.getReviewer(), f.getReviewedAt(), f.getSources());
    }

    // Breeds ----------------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageOf<Row> breeds(String query, int page, int size) {
        return PageOf.of(breeds.findByNameContainingIgnoreCase(query == null ? "" : query.strip(),
                PageOf.request(page, size, Sort.by("position", "name"))), b -> new Row(b.getId(),
                b.isIndian() ? "INDIAN" : "OTHER", b.getSlug(), b.getName(), b.getStatus().name(),
                Sources.reviewer(b.getReviewer(), b.getReviewedAt()) == null, b.getUpdatedAt()));
    }

    @Transactional(readOnly = true)
    public Saved<BreedForm> breed(long id) {
        Breed b = findBreed(id);
        return new Saved<>(id, b.getStatus().name(), breedForm(b));
    }

    public Saved<BreedForm> saveBreed(Long id, BreedForm form, long by) {
        if (form.weightKgMin() > form.weightKgMax() || form.lifespanMin() > form.lifespanMax()) {
            throw ApiProblem.badRequest("breed.range", "The smallest value must not be bigger than the largest.");
        }
        Breed breed = id == null ? new Breed(form.slug(), form.name(), form.size(), form.energy(), form.coat(),
                form.heatTolerance()) : findBreed(id);
        breed.apply(form, by);
        return savedBreed(breed, by);
    }

    public Saved<BreedForm> breedStatus(long id, Article.Status status, long by) {
        Breed breed = findBreed(id);
        breed.changeStatus(status, by);
        return savedBreed(breed, by);
    }

    public Saved<BreedForm> breedReview(long id, VetReview review, long by) {
        Breed breed = findBreed(id);
        breed.recordReview(reviewer(review), review.reviewedAt(), by);
        return savedBreed(breed, by);
    }

    @Transactional(readOnly = true)
    public List<BreedPhoto> breedPhotos(long id) {
        return findBreed(id).getPhotos().stream().map(KnowledgeAdmin::breedPhoto).toList();
    }

    public List<BreedPhoto> addBreedPhoto(long id, byte[] upload, BreedPhotoForm form, long by) {
        Breed breed = findBreed(id);
        if (breed.getPhotos().size() >= MOST_BREED_PHOTOS) {
            throw ApiProblem.badRequest("photo.too_many", "A breed can have up to " + MOST_BREED_PHOTOS + " photos.");
        }
        long mediaId = media.storePublicPhoto(upload, by);
        breed.addPhoto(Map.of(
                "media_id", mediaId,
                "alt", form.alt().strip(),
                "credit", form.credit().strip(),
                "permission", Map.of(
                        "given_by", form.givenBy().strip(),
                        "given_on", form.givenOn().toString(),
                        "kept_at", form.keptAt().strip()),
                "added_by", by,
                "added_at", clock.instant().toString()), by);
        save(() -> breeds.saveAndFlush(breed));
        cache.clear();
        return breedPhotos(id);
    }

    public List<BreedPhoto> removeBreedPhoto(long id, long mediaId, long by) {
        Breed breed = findBreed(id);
        if (!breed.removePhoto(mediaId, by)) {
            throw ApiProblem.notFound("photo.unknown", "This breed has no such photo.");
        }
        media.forget(mediaId, by);
        save(() -> breeds.saveAndFlush(breed));
        cache.clear();
        return breedPhotos(id);
    }

    @SuppressWarnings("unchecked")
    private static BreedPhoto breedPhoto(Map<String, Object> photo) {
        Map<String, Object> permission = (Map<String, Object>) photo.getOrDefault("permission", Map.of());
        return new BreedPhoto(((Number) photo.get("media_id")).longValue(), text(photo.get("alt")),
                text(photo.get("credit")), text(permission.get("given_by")), text(permission.get("given_on")),
                text(permission.get("kept_at")), text(photo.get("added_at")));
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    public void deleteBreed(long id, long by) {
        findBreed(id).markDeleted(by, clock.instant());
        cache.clear();
    }

    private Saved<BreedForm> savedBreed(Breed breed, long by) {
        Breed saved = save(() -> breeds.saveAndFlush(breed));
        Saved<BreedForm> result = new Saved<>(saved.getId(), saved.getStatus().name(), breedForm(saved));
        revisions.record(Revisions.Target.BREED, saved.getId(), result, by);
        cache.clear();
        return result;
    }

    private Breed findBreed(long id) {
        return breeds.findById(id).orElseThrow(() -> ApiProblem.notFound("breed.unknown", "There is no such breed."));
    }

    private static BreedForm breedForm(Breed b) {
        Map<String, Number> weight = b.getWeightKg();
        Map<String, Number> life = b.getLifespanYears();
        return new BreedForm(b.getSlug(), b.getName(), b.getAliases(), b.isIndian(), b.getSize(), b.getEnergy(),
                b.getCoat(), b.getHeatTolerance(), b.isApartmentFit(), number(weight, "min"), number(weight, "max"),
                (int) number(life, "min"), (int) number(life, "max"), b.getOrigin(), b.getTagline(), b.getTabs(),
                b.getHealthItems(), b.getTone(), b.getPosition(), b.getReviewer(), b.getReviewedAt(), b.getSources());
    }

    private static double number(Map<String, Number> values, String key) {
        Number value = values == null ? null : values.get(key);
        return value == null ? 0 : value.doubleValue();
    }

    // Shared ----------------------------------------------------------------------------------------------

    /** Checks the date against today in India, and stores the name in the shape the public pages read. */
    private Map<String, Object> reviewer(VetReview review) {
        if (review.reviewedAt().isAfter(LocalDate.now(clock.withZone(java.time.ZoneId.of("Asia/Kolkata"))))) {
            throw ApiProblem.badRequest("review.future", "The review date cannot be in the future.");
        }
        Map<String, Object> reviewer = new java.util.LinkedHashMap<>();
        reviewer.put("name", review.name().strip());
        if (review.registrationNo() != null && !review.registrationNo().isBlank()) {
            reviewer.put("registration_no", review.registrationNo().strip());
        }
        return reviewer;
    }

    /** A second row with the same short name breaks a unique index: tell the editor plainly. */
    private static <T> T save(java.util.function.Supplier<T> saving) {
        try {
            return Objects.requireNonNull(saving.get());
        } catch (DataIntegrityViolationException e) {
            throw ApiProblem.conflict("slug.taken", "Another entry already uses this short name (slug), or a rule of the table was broken.");
        }
    }
}
