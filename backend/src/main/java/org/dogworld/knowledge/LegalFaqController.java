package org.dogworld.knowledge;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Open to everyone. */
@RestController
class LegalFaqController {

    private final LegalFaqService service;

    LegalFaqController(LegalFaqService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/legal/faq")
    List<LegalFaqService.Faq> faq() {
        return service.faq();
    }
}
