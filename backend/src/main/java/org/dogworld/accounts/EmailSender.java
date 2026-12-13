package org.dogworld.accounts;

/** Sends an email. A real SMTP sender replaces LogEmailSender at deployment. */
interface EmailSender {

    void send(String to, String subject, String text);
}
