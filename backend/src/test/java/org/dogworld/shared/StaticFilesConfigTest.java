package org.dogworld.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.web.server.MimeMappings;
import org.springframework.boot.web.server.servlet.ConfigurableServletWebServerFactory;

class StaticFilesConfigTest {

    @Test
    void theHomeScreenFileIsSentAsAManifestAndOtherTypesStayAsTheyWere() {
        ConfigurableServletWebServerFactory factory = mock();

        new StaticFilesConfig().manifestType().customize(factory);

        var mappings = ArgumentCaptor.forClass(MimeMappings.class);
        verify(factory).setMimeMappings(mappings.capture());
        assertThat(mappings.getValue().get("webmanifest")).isEqualTo("application/manifest+json");
        assertThat(mappings.getValue().get("html")).isEqualTo("text/html");
        assertThat(mappings.getValue().get("svg")).isEqualTo("image/svg+xml");
    }
}
