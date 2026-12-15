package org.dogworld.directory;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** The shape of the reply. Who may call it is tested with the security rules (WebTest). */
class EmergencyControllerTest {

    private final EmergencyService service = mock();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new EmergencyController(service)).build();

    @Test
    void withoutACityTheBengaluruListIsReturned() throws Exception {
        var entry = new EmergencyService.Entry("h", "HOSPITAL", "City Hospital", "Indiranagar", null, null, null,
                List.of("080 1234"), null, null, true, true, true, null, null, null);
        when(service.find("Bengaluru"))
                .thenReturn(new EmergencyService.Emergency("Bengaluru", List.of(entry), List.of(), List.of()));

        mvc.perform(get("/api/v1/emergency"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Bengaluru"))
                .andExpect(jsonPath("$.hospitals[0].name").value("City Hospital"))
                .andExpect(jsonPath("$.hospitals[0].phones[0]").value("080 1234"))
                .andExpect(jsonPath("$.hospitals[0].openNow").value(true));
    }

    @Test
    void anotherCityCanBeAskedFor() throws Exception {
        mvc.perform(get("/api/v1/emergency").param("city", " Mysuru "));

        verify(service).find("Mysuru");
    }
}
