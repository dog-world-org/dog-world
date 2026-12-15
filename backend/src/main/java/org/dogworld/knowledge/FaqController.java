package org.dogworld.knowledge;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Open to everyone. */
@RestController
class FaqController {

    private final FaqService service;

    FaqController(FaqService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/legal/faq")
    List<FaqService.Faq> legal() {
        return service.legal();
    }

    /** Rescue, sterilisation, feeding and neighbours. The page groups them by topic. */
    @GetMapping("/api/v1/faq")
    List<FaqService.Faq> general() {
        return service.general();
    }
}
