package org.dogworld.healthcard;

import java.util.List;

import jakarta.validation.Valid;

import org.dogworld.shared.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in person's own dogs. Needs a sign-in (the /api/** rule); works only on the caller's dogs. */
@RestController
@RequestMapping("/api/v1/me/dogs")
class HealthCardController {

    private final HealthCard cards;

    HealthCardController(HealthCard cards) {
        this.cards = cards;
    }

    @GetMapping
    List<HealthCard.DogView> list(@AuthenticationPrincipal Jwt jwt) {
        return cards.list(CurrentUser.id(jwt));
    }

    @GetMapping("/due-soon")
    List<HealthCard.Due> dueSoon(@AuthenticationPrincipal Jwt jwt) {
        return cards.dueSoon(CurrentUser.id(jwt));
    }

    @GetMapping("/{id}")
    HealthCard.DogView get(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return cards.get(CurrentUser.id(jwt), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    HealthCard.DogView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody HealthCard.DogForm form) {
        return cards.create(CurrentUser.id(jwt), form);
    }

    @PutMapping("/{id}")
    HealthCard.DogView update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody HealthCard.DogForm form) {
        return cards.update(CurrentUser.id(jwt), id, form);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        cards.delete(CurrentUser.id(jwt), id);
    }
}
