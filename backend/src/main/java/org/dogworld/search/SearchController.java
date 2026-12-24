package org.dogworld.search;

import java.util.List;

import jakarta.validation.constraints.Size;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Open to everyone. */
@RestController
@Validated
class SearchController {

    private final SearchService search;

    SearchController(SearchService search) {
        this.search = search;
    }

    @GetMapping("/api/v1/search")
    List<SearchService.Result> search(@RequestParam(defaultValue = "") @Size(max = 100) String q) {
        return search.search(q);
    }
}
