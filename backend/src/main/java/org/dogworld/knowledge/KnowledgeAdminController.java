package org.dogworld.knowledge;

import java.io.IOException;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.dogworld.shared.CurrentUser;
import org.dogworld.shared.PageOf;
import org.dogworld.shared.Revisions;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** OWNER and ADMIN only (the /api/v1/admin/** rule in SecurityConfig). */
@RestController
@RequestMapping("/api/v1/admin")
class KnowledgeAdminController {

    record StatusChange(@NotNull Article.Status status) {
    }

    private final KnowledgeAdmin admin;
    private final Revisions revisions;

    KnowledgeAdminController(KnowledgeAdmin admin, Revisions revisions) {
        this.admin = admin;
        this.revisions = revisions;
    }

    @GetMapping("/articles")
    PageOf<KnowledgeAdmin.Row> articles(@RequestParam(required = false) List<Article.Kind> kind,
            @RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return admin.articles(kind, q, page, size);
    }

    @GetMapping("/articles/{id}")
    KnowledgeAdmin.Saved<KnowledgeAdmin.ArticleForm> article(@PathVariable long id) {
        return admin.article(id);
    }

    @PostMapping("/articles")
    @ResponseStatus(HttpStatus.CREATED)
    KnowledgeAdmin.Saved<KnowledgeAdmin.ArticleForm> createArticle(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody KnowledgeAdmin.ArticleForm form) {
        return admin.saveArticle(null, form, CurrentUser.id(jwt));
    }

    @PutMapping("/articles/{id}")
    KnowledgeAdmin.Saved<KnowledgeAdmin.ArticleForm> updateArticle(@AuthenticationPrincipal Jwt jwt,
            @PathVariable long id, @Valid @RequestBody KnowledgeAdmin.ArticleForm form) {
        return admin.saveArticle(id, form, CurrentUser.id(jwt));
    }

    @PutMapping("/articles/{id}/status")
    KnowledgeAdmin.Saved<KnowledgeAdmin.ArticleForm> articleStatus(@AuthenticationPrincipal Jwt jwt,
            @PathVariable long id, @Valid @RequestBody StatusChange body) {
        return admin.articleStatus(id, body.status(), CurrentUser.id(jwt));
    }

    @PutMapping("/articles/{id}/review")
    KnowledgeAdmin.Saved<KnowledgeAdmin.ArticleForm> articleReview(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody KnowledgeAdmin.VetReview body) {
        return admin.articleReview(id, body, CurrentUser.id(jwt));
    }

    @DeleteMapping("/articles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteArticle(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        admin.deleteArticle(id, CurrentUser.id(jwt));
    }

    @GetMapping("/articles/{id}/revisions")
    List<Revisions.Revision> articleRevisions(@PathVariable long id) {
        return revisions.latest(Revisions.Target.ARTICLE, id);
    }

    @GetMapping("/foods")
    PageOf<KnowledgeAdmin.Row> foods(@RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return admin.foods(q, page, size);
    }

    @GetMapping("/foods/{id}")
    KnowledgeAdmin.Saved<KnowledgeAdmin.FoodForm> food(@PathVariable long id) {
        return admin.food(id);
    }

    @PostMapping("/foods")
    @ResponseStatus(HttpStatus.CREATED)
    KnowledgeAdmin.Saved<KnowledgeAdmin.FoodForm> createFood(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody KnowledgeAdmin.FoodForm form) {
        return admin.saveFood(null, form, CurrentUser.id(jwt));
    }

    @PutMapping("/foods/{id}")
    KnowledgeAdmin.Saved<KnowledgeAdmin.FoodForm> updateFood(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody KnowledgeAdmin.FoodForm form) {
        return admin.saveFood(id, form, CurrentUser.id(jwt));
    }

    @PutMapping("/foods/{id}/status")
    KnowledgeAdmin.Saved<KnowledgeAdmin.FoodForm> foodStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody StatusChange body) {
        return admin.foodStatus(id, body.status(), CurrentUser.id(jwt));
    }

    @PutMapping("/foods/{id}/review")
    KnowledgeAdmin.Saved<KnowledgeAdmin.FoodForm> foodReview(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody KnowledgeAdmin.VetReview body) {
        return admin.foodReview(id, body, CurrentUser.id(jwt));
    }

    @DeleteMapping("/foods/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteFood(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        admin.deleteFood(id, CurrentUser.id(jwt));
    }

    @GetMapping("/foods/{id}/revisions")
    List<Revisions.Revision> foodRevisions(@PathVariable long id) {
        return revisions.latest(Revisions.Target.FOOD, id);
    }

    @GetMapping("/breeds")
    PageOf<KnowledgeAdmin.Row> breeds(@RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return admin.breeds(q, page, size);
    }

    @GetMapping("/breeds/{id}")
    KnowledgeAdmin.Saved<KnowledgeAdmin.BreedForm> breed(@PathVariable long id) {
        return admin.breed(id);
    }

    @PostMapping("/breeds")
    @ResponseStatus(HttpStatus.CREATED)
    KnowledgeAdmin.Saved<KnowledgeAdmin.BreedForm> createBreed(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody KnowledgeAdmin.BreedForm form) {
        return admin.saveBreed(null, form, CurrentUser.id(jwt));
    }

    @PutMapping("/breeds/{id}")
    KnowledgeAdmin.Saved<KnowledgeAdmin.BreedForm> updateBreed(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody KnowledgeAdmin.BreedForm form) {
        return admin.saveBreed(id, form, CurrentUser.id(jwt));
    }

    @PutMapping("/breeds/{id}/status")
    KnowledgeAdmin.Saved<KnowledgeAdmin.BreedForm> breedStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody StatusChange body) {
        return admin.breedStatus(id, body.status(), CurrentUser.id(jwt));
    }

    @PutMapping("/breeds/{id}/review")
    KnowledgeAdmin.Saved<KnowledgeAdmin.BreedForm> breedReview(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody KnowledgeAdmin.VetReview body) {
        return admin.breedReview(id, body, CurrentUser.id(jwt));
    }

    @DeleteMapping("/breeds/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBreed(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        admin.deleteBreed(id, CurrentUser.id(jwt));
    }

    @GetMapping("/breeds/{id}/photos")
    List<KnowledgeAdmin.BreedPhoto> breedPhotos(@PathVariable long id) {
        return admin.breedPhotos(id);
    }

    /** A photo and its permission record, sent as a form upload ("photo" plus the record's fields). */
    @PostMapping(path = "/breeds/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    List<KnowledgeAdmin.BreedPhoto> addBreedPhoto(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @RequestParam("photo") MultipartFile photo, @Valid KnowledgeAdmin.BreedPhotoForm form)
            throws IOException {
        return admin.addBreedPhoto(id, photo.getBytes(), form, CurrentUser.id(jwt));
    }

    @DeleteMapping("/breeds/{id}/photos/{mediaId}")
    List<KnowledgeAdmin.BreedPhoto> removeBreedPhoto(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @PathVariable long mediaId) {
        return admin.removeBreedPhoto(id, mediaId, CurrentUser.id(jwt));
    }

    @GetMapping("/breeds/{id}/revisions")
    List<Revisions.Revision> breedRevisions(@PathVariable long id) {
        return revisions.latest(Revisions.Target.BREED, id);
    }
}
