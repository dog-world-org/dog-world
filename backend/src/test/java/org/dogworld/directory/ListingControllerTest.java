package org.dogworld.directory;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ListingControllerTest {

    private final ListingService service = mock();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ListingController(service)).build();

    @Test
    void legalContactsComeInTwoListsOrganisationsAndLawyers() throws Exception {
        var org = listing("nalsa", "LEGAL_AID", "NALSA helpline");
        var lawyer = listing("a-lawyer", "LAWYER", "A. Lawyer");
        when(service.find(Set.of(Place.Type.LEGAL_AID), "Bengaluru")).thenReturn(List.of(org));
        when(service.find(Set.of(Place.Type.LAWYER), "Bengaluru")).thenReturn(List.of(lawyer));

        mvc.perform(get("/api/v1/legal/contacts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organisations[0].name").value("NALSA helpline"))
                .andExpect(jsonPath("$.lawyers[0].name").value("A. Lawyer"));
    }

    @ParameterizedTest
    @CsvSource({"grooming, GROOMER", "home-vet, HOME_VET"})
    void eachKindOfProviderAsksForItsOwnType(String kind, Place.Type type) throws Exception {
        when(service.find(Set.of(type), "Mysuru")).thenReturn(List.of(listing("x", type.name(), "Provider")));

        mvc.perform(get("/api/v1/providers/" + kind).param("city", " Mysuru "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Mysuru"))
                .andExpect(jsonPath("$.providers[0].name").value("Provider"));
        verify(service).find(Set.of(type), "Mysuru");
    }

    @Test
    void anUnknownKindOfProviderIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/providers/lawyers")).andExpect(status().isNotFound());
    }

    private static ListingService.Listing listing(String slug, String type, String name) {
        return new ListingService.Listing(slug, type, name, null, null, List.of(), null, null, null, null, null,
                List.of(), null, null, false, null, null, null, false);
    }
}
