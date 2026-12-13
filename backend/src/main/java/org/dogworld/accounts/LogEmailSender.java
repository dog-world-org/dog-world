package org.dogworld.accounts;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * There is no email server yet. In dev and test the email is written to the log, so the link can be opened.
 * Anywhere else nothing is written, because a link in a log would let its reader take over the account.
 */
@Component
class LogEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LogEmailSender.class);

    private final boolean logLinks;

    LogEmailSender(@Value("${dogworld.email.log-links}") boolean logLinks) {
        this.logLinks = logLinks;
    }

    @Override
    public void send(String to, String subject, String text) {
        if (logLinks) {
            log.info("Email to {}: {}\n{}", to, subject, text);
        } else {
            log.warn("Email not sent ({}): no email server is set up.", subject);
        }
    }
}
