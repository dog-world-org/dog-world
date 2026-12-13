package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(OutputCaptureExtension.class)
class MailerTest {

    private static final String TO = "someone@example.org";
    private static final String LINK = "link-with-secret";

    private final JavaMailSender smtp = mock();

    @Test
    void whileEmailIsOffNothingIsSentAndNeitherLinkNorAddressIsLogged(CapturedOutput output) {
        mailer(false, false).send(TO, "Reset", LINK);

        verifyNoInteractions(smtp);
        assertThat(output).doesNotContain(LINK).doesNotContain(TO);
    }

    @Test
    void aDeveloperCanHaveTheLinkLoggedWhileEmailIsOff(CapturedOutput output) {
        mailer(false, true).send(TO, "Reset", LINK);

        verifyNoInteractions(smtp);
        assertThat(output).contains(LINK);
    }

    @Test
    void whileEmailIsOnTheMessageIsSentAndTheLinkIsNotLogged(CapturedOutput output) {
        mailer(true, true).send(TO, "Reset", LINK);

        var sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(smtp).send(sent.capture());
        assertThat(sent.getValue().getFrom()).isEqualTo("hello@dogworld.example");
        assertThat(sent.getValue().getTo()).containsExactly(TO);
        assertThat(sent.getValue().getSubject()).isEqualTo("Reset");
        assertThat(sent.getValue().getText()).isEqualTo(LINK);
        assertThat(output).doesNotContain(LINK);
    }

    @Test
    void aFailedDeliveryDoesNotFailTheRequestOrLogTheAddress(CapturedOutput output) {
        doThrow(new MailSendException("rejected " + TO)).when(smtp).send(org.mockito.ArgumentMatchers
                .any(SimpleMailMessage.class));

        mailer(true, false).send(TO, "Reset", LINK);

        assertThat(output).contains("Could not send an email").doesNotContain(TO).doesNotContain(LINK);
    }

    @Test
    void insideADatabaseChangeTheMailWaitsForTheCommit() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            mailer(true, false).send(TO, "Reset", LINK);
            verifyNoInteractions(smtp);

            TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCommit());

            verify(smtp).send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void turningEmailOnWithoutAServerOrSenderStopsTheStart() {
        assertThatThrownBy(() -> new Mailer(null, true, false, "hello@dogworld.example", Runnable::run))
                .hasMessageContaining("spring.mail.host");
        assertThatThrownBy(() -> new Mailer(smtp, true, false, "", Runnable::run))
                .hasMessageContaining("dogworld.email.from");
    }

    private Mailer mailer(boolean enabled, boolean logLinks) {
        return new Mailer(smtp, enabled, logLinks, "hello@dogworld.example", Runnable::run);
    }
}
