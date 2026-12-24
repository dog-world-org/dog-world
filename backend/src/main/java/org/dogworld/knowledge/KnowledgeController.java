package org.dogworld.knowledge;

import java.util.List;

import jakarta.validation.constraints.Pattern;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Open to everyone: first aid, foods, breeds and the street dog guide. */
@RestController
@Validated
class KnowledgeController {

    private static final String SLUG = "[a-z0-9-]{1,80}";

    private final KnowledgeService service;

    KnowledgeController(KnowledgeService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/first-aid")
    List<KnowledgeService.GuideSummary> firstAid() {
        return service.firstAid();
    }

    @GetMapping("/api/v1/first-aid/{slug}")
    KnowledgeService.Guide guide(@PathVariable @Pattern(regexp = SLUG) String slug) {
        return service.guide(slug);
    }

    @GetMapping("/api/v1/foods")
    List<KnowledgeService.Food> foods() {
        return service.foods();
    }

    @GetMapping("/api/v1/breeds")
    List<KnowledgeService.BreedSummary> breeds() {
        return service.breeds();
    }

    @GetMapping("/api/v1/breeds/{slug}")
    KnowledgeService.BreedPage breed(@PathVariable @Pattern(regexp = SLUG) String slug) {
        return service.breed(slug);
    }

    @GetMapping("/api/v1/street-dogs/guide")
    List<KnowledgeService.GuidePart> lawGuide() {
        return service.lawGuide();
    }
}
