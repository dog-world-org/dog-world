package org.dogworld.directory;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.dogworld.shared.CurrentUser;
import org.dogworld.shared.PageOf;
import org.dogworld.shared.Revisions;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** OWNER and ADMIN only (the /api/v1/admin/** rule in SecurityConfig). */
@RestController
@RequestMapping("/api/v1/admin/places")
class PlaceAdminController {

    record StatusChange(@NotNull Place.Status status) {
    }

    private final PlaceAdmin admin;
    private final Revisions revisions;

    PlaceAdminController(PlaceAdmin admin, Revisions revisions) {
        this.admin = admin;
        this.revisions = revisions;
    }

    @GetMapping
    PageOf<PlaceAdmin.Row> list(@RequestParam(required = false) List<Place.Type> type,
            @RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "false") boolean unchecked,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return admin.list(type, q, unchecked, page, size);
    }

    @GetMapping("/{id}")
    PlaceAdmin.Saved get(@PathVariable long id) {
        return admin.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PlaceAdmin.Saved create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PlaceAdmin.PlaceForm form) {
        return admin.save(null, form, CurrentUser.id(jwt));
    }

    @PutMapping("/{id}")
    PlaceAdmin.Saved update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody PlaceAdmin.PlaceForm form) {
        return admin.save(id, form, CurrentUser.id(jwt));
    }

    @PutMapping("/{id}/status")
    PlaceAdmin.Saved status(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody StatusChange body) {
        return admin.changeStatus(id, body.status(), CurrentUser.id(jwt));
    }

    @PostMapping("/{id}/check")
    PlaceAdmin.Saved check(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody PlaceAdmin.Check body) {
        return admin.markChecked(id, body, CurrentUser.id(jwt));
    }

    @DeleteMapping("/{id}/check")
    PlaceAdmin.Saved uncheck(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return admin.markUnchecked(id, CurrentUser.id(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        admin.delete(id, CurrentUser.id(jwt));
    }

    @GetMapping("/{id}/revisions")
    List<Revisions.Revision> revisions(@PathVariable long id) {
        return revisions.latest(Revisions.Target.PLACE, id);
    }
}
