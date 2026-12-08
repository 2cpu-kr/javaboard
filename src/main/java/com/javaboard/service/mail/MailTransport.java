package com.javaboard.service.mail;

import org.springframework.mail.SimpleMailMessage;

/** Hands a mail to an SMTP server (tests record mails instead). Throws a {@code MailException} when it fails. */
public interface MailTransport {

    void send(MailServer server, String password, SimpleMailMessage message);
}
