package org.dogworld.accounts;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Accounts as OWNERs and ADMINs see and manage them. The URL rule already requires one of those roles. */
@RestController
@RequestMapping("/api/v1/admin/users")
class AdminUserController {

    record UserRow(long id, String email, String displayName, String role, String status, boolean emailVerified) {
    }

    record UserPage(List<UserRow> items, int page, int size, long total) {
    }

    record EnabledRequest(@NotNull Boolean enabled) {
    }

    record RoleRequest(@NotNull Role role) {
    }

    private final UserAdminService service;

    AdminUserController(UserAdminService service) {
        this.service = service;
    }

    @GetMapping
    UserPage list(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Role viewer = service.actor(id(jwt)).getRole();
        var found = service.list(page, size);
        return new UserPage(found.map(user -> row(user, viewer)).getContent(), page, size,
                found.getTotalElements());
    }

    @PutMapping("/{id}/enabled")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void setEnabled(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody EnabledRequest body) {
        service.setEnabled(id(jwt), id, body.enabled());
    }

    @PutMapping("/{id}/role")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeRole(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody RoleRequest body) {
        service.changeRole(id(jwt), id, body.role());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.delete(id(jwt), id);
    }

    /** An ADMIN does not see an OWNER's email address. */
    private static UserRow row(AppUser user, Role viewer) {
        boolean hidden = viewer != Role.OWNER && user.getRole() == Role.OWNER;
        return new UserRow(user.getId(), hidden ? null : user.getEmail(), user.getDisplayName(),
                user.getRole().name(), user.getStatus().name(), user.isEmailVerified());
    }

    private static long id(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
