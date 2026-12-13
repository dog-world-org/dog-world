package org.dogworld.accounts;

/** Sends an email. */
interface EmailSender {

    void send(String to, String subject, String text);
}
