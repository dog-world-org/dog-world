package org.dogworld.search;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Size;

import org.dogworld.accounts.RateLimiter;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Open to everyone. */
@RestController
@Validated
class SearchController {

    private final SearchService search;
    private final RateLimiter limiter;

    SearchController(SearchService search, RateLimiter limiter) {
        this.search = search;
        this.limiter = limiter;
    }

    @GetMapping("/api/v1/search")
    List<SearchService.Result> search(@RequestParam(defaultValue = "") @Size(max = 100) String q,
            HttpServletRequest request) {
        limiter.checkSearch(request.getRemoteAddr());
        return search.search(q);
    }
}
