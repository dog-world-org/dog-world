package org.dogworld.knowledge;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class FaqControllerTest {

    private final FaqService service = mock();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FaqController(service)).build();

    @Test
    void theFaqIsReturnedWithItsSourcesAndNoReviewerYet() throws Exception {
        when(service.legal()).thenReturn(List.of(new FaqService.Faq("feeding", null, "Can I feed?", List.of("Yes."),
                LocalDate.parse("2026-12-15"), null, null, false,
                List.of(new FaqService.Source("https://example.org", "Source", "2026-12-15")))));

        mvc.perform(get("/api/v1/legal/faq"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].question").value("Can I feed?"))
                .andExpect(jsonPath("$[0].lastReviewed").value("2026-12-15"))
                .andExpect(jsonPath("$[0].reviewedBy").doesNotExist())
                .andExpect(jsonPath("$[0].sources[0].url").value("https://example.org"));
    }

    @Test
    void theGeneralFaqIsOnItsOwnAddressWithTopicAndVetReviewFlag() throws Exception {
        when(service.general()).thenReturn(List.of(new FaqService.Faq("bite", "NEIGHBOURS", "A dog bit someone?",
                List.of("Wash the wound."), LocalDate.parse("2026-12-15"), null, null, true, List.of())));

        mvc.perform(get("/api/v1/faq"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].topic").value("NEIGHBOURS"))
                .andExpect(jsonPath("$[0].vetReviewPending").value(true));
    }
}
