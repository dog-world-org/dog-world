package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class DeviceTest {

    @Test
    void onlyAShortenedNetworkAddressIsKept() {
        assertThat(Device.approximate("203.0.113.7")).isEqualTo("203.0.113.x");
        assertThat(Device.approximate("2001:db8:1234:5678:0:0:0:1")).isEqualTo("2001:db8:1234:x");
    }

    @Test
    void veryLongUserAgentIsCutTo200Characters() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("User-Agent", "a".repeat(5000));

        assertThat(Device.of(request).userAgent()).hasSize(200);
    }
}
