package org.dogworld.accounts;

import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Sends email through the SMTP server named in the spring.mail.* settings, but only while
 * dogworld.email.enabled is true. While it is false nothing leaves the computer. Links in an email give
 * access to an account, so they are written to the log only when a developer asks for that
 * (dogworld.email.log-links).
 */
@Component
class Mailer implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(Mailer.class);

    private final JavaMailSender smtp;
    private final boolean enabled;
    private final boolean logLinks;
    private final String from;
    private final Executor background;

    @Autowired
    Mailer(ObjectProvider<JavaMailSender> smtp,
            @Value("${dogworld.email.enabled:false}") boolean enabled,
            @Value("${dogworld.email.log-links:false}") boolean logLinks,
            @Value("${dogworld.email.from:}") String from) {
        // In the background, so a request takes as long for an unknown email as for a known one.
        this(smtp.getIfAvailable(), enabled, logLinks, from, task -> Thread.ofVirtual().start(task));
    }

    Mailer(JavaMailSender smtp, boolean enabled, boolean logLinks, String from, Executor background) {
        if (enabled && (smtp == null || from.isBlank())) {
            throw new IllegalStateException(
                    "dogworld.email.enabled is true, so spring.mail.host and dogworld.email.from must be set.");
        }
        this.smtp = smtp;
        this.enabled = enabled;
        this.logLinks = logLinks;
        this.from = from;
        this.background = background;
    }

    @Override
    public void send(String to, String subject, String text) {
        if (!enabled) {
            if (logLinks) {
                log.info("Email is off. It would have gone to {}: {}\n{}", to, subject, text);
            } else {
                log.info("Email is off, so nothing was sent ({}).", subject);
            }
            return;
        }
        afterCommit(() -> background.execute(() -> deliver(to, subject, text)));
    }

    /** A link must not arrive before the database knows about it, nor after a change that was rolled back. */
    private static void afterCommit(Runnable task) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            task.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                task.run();
            }
        });
    }

    private void deliver(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        try {
            smtp.send(message);
        } catch (MailException e) {
            // The error text can hold addresses, so only its kind is logged.
            log.error("Could not send an email ({}): {}", subject, e.getClass().getSimpleName());
        }
    }
}
