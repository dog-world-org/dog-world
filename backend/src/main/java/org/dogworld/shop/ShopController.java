package org.dogworld.shop;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/v1/shop-links is open to everyone; the /api/v1/admin addresses need OWNER or ADMIN. */
@RestController
class ShopController {

    record StatusChange(@NotNull ShopLink.Status status) {
    }

    private final ShopService shop;
    private final ShopAdmin admin;
    private final Revisions revisions;

    ShopController(ShopService shop, ShopAdmin admin, Revisions revisions) {
        this.shop = shop;
        this.admin = admin;
        this.revisions = revisions;
    }

    @GetMapping("/api/v1/shop-links")
    List<ShopService.Link> links() {
        return shop.published();
    }

    @GetMapping("/api/v1/admin/shop-links")
    PageOf<ShopAdmin.Row> list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return admin.list(q, page, size);
    }

    @GetMapping("/api/v1/admin/shop-links/{id}")
    ShopAdmin.Saved get(@PathVariable long id) {
        return admin.get(id);
    }

    @PostMapping("/api/v1/admin/shop-links")
    @ResponseStatus(HttpStatus.CREATED)
    ShopAdmin.Saved create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ShopAdmin.LinkForm form) {
        return admin.save(null, form, CurrentUser.id(jwt));
    }

    @PutMapping("/api/v1/admin/shop-links/{id}")
    ShopAdmin.Saved update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody ShopAdmin.LinkForm form) {
        return admin.save(id, form, CurrentUser.id(jwt));
    }

    @PutMapping("/api/v1/admin/shop-links/{id}/status")
    ShopAdmin.Saved status(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody StatusChange body) {
        return admin.changeStatus(id, body.status(), CurrentUser.id(jwt));
    }

    @DeleteMapping("/api/v1/admin/shop-links/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        admin.delete(id, CurrentUser.id(jwt));
    }

    @GetMapping("/api/v1/admin/shop-links/{id}/revisions")
    List<Revisions.Revision> revisions(@PathVariable long id) {
        return revisions.latest(Revisions.Target.SHOP_LINK, id);
    }
}
