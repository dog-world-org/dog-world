package org.dogworld.accounts;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.dogworld.accounts.RateLimiter.Limit;
import org.dogworld.shared.CurrentUser;
import org.dogworld.shared.PageOf;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Saved items, suggestions, download my data and delete my account. Every /me address needs a sign-in. */
@RestController
class MyDataController {

    record SavedList(@NotNull @Size(max = MyDataService.MOST_SAVED) @Valid List<MyDataService.SavedItem> items) {
    }

    record DeleteRequest(@NotNull @Size(max = 200) String password) {
    }

    record Review(@NotNull Suggestion.Status status, @Size(max = 500) String note) {
    }

    private final MyDataService myData;
    private final RateLimiter limiter;

    MyDataController(MyDataService myData, RateLimiter limiter) {
        this.myData = myData;
        this.limiter = limiter;
    }

    @GetMapping("/api/v1/me/saved")
    List<Map<String, String>> saved(@AuthenticationPrincipal Jwt jwt) {
        return myData.saved(CurrentUser.id(jwt));
    }

    @PutMapping("/api/v1/me/saved")
    List<Map<String, String>> changeSaved(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SavedList body) {
        return myData.changeSaved(CurrentUser.id(jwt), body.items());
    }

    @PostMapping("/api/v1/me/suggestions")
    @ResponseStatus(HttpStatus.CREATED)
    MyDataService.SuggestionView suggest(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MyDataService.SuggestionForm form) {
        limiter.check(Limit.SUGGESTION_USER, jwt.getSubject());
        return myData.suggest(CurrentUser.id(jwt), form);
    }

    @GetMapping("/api/v1/me/suggestions")
    List<MyDataService.SuggestionView> mySuggestions(@AuthenticationPrincipal Jwt jwt) {
        return myData.mySuggestions(CurrentUser.id(jwt));
    }

    /** Everything the site keeps about the caller, as a JSON file to download. */
    @GetMapping("/api/v1/me/export")
    ResponseEntity<MyDataService.Export> export(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dog-world-my-data.json\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(myData.export(CurrentUser.id(jwt)));
    }

    /** POST, not DELETE, because it carries the password in its body. */
    @PostMapping("/api/v1/me/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteAccount(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DeleteRequest body) {
        limiter.check(Limit.DELETE_ACCOUNT_USER, jwt.getSubject());
        myData.deleteAccount(CurrentUser.id(jwt), body.password());
    }

    @GetMapping("/api/v1/admin/suggestions")
    PageOf<MyDataService.QueueItem> queue(@RequestParam(defaultValue = "OPEN") Suggestion.Status status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return myData.queue(status, page, size);
    }

    @PutMapping("/api/v1/admin/suggestions/{id}")
    MyDataService.SuggestionView review(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody Review body) {
        return myData.review(id, body.status(), body.note(), CurrentUser.id(jwt));
    }
}
