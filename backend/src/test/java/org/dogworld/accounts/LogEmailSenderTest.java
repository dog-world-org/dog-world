package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class LogEmailSenderTest {

    @Test
    void outsideDevNeitherTheLinkNorTheAddressIsLogged(CapturedOutput output) {
        new LogEmailSender(false).send("someone@example.org", "Reset", "link-with-secret");

        assertThat(output).doesNotContain("link-with-secret").doesNotContain("someone@example.org");
    }

    @Test
    void inDevTheLinkIsLoggedSoItCanBeOpened(CapturedOutput output) {
        new LogEmailSender(true).send("someone@example.org", "Reset", "link-with-secret");

        assertThat(output).contains("link-with-secret");
    }
}
