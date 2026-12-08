package com.javaboard.service.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Sends the site's plain-text mails through the SMTP server of {@link MailSettings}. Sending happens on a background
 * thread, so a page answers equally fast whether or not a mail went out (account recovery must not tell who is a
 * member), and a slow or failing mail server never holds a request or a database connection. Failures are logged
 * without the address or the content (property {@code javaboard.mail.async=false} sends at once, for tests). Only the
 * administrators' test mail waits for the server, to show what went wrong.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final MailSettings settings;
    private final MailTransport transport;
    private final Executor executor;

    public MailService(MailSettings settings, MailTransport transport, @Value("${javaboard.mail.async:true}") boolean async) {
        this.settings = settings;
        this.transport = transport;
        this.executor = async ? Executors.newSingleThreadExecutor(Thread.ofVirtual().name("mail-", 0).factory())
                : Runnable::run;
    }

    public boolean available() {
        return settings.configured();
    }

    /** Queues a plain-text mail; does nothing when mail is not set up. */
    public void send(String to, String subject, String text) {
        settings.server().ifPresent(server -> {
            var message = message(server, to, subject, text);
            executor.execute(() -> {
                try {
                    transport.send(server, settings.password(), message);
                } catch (MailException | IllegalStateException e) {
                    log.warn("Sending a mail failed: {}", e.getClass().getSimpleName());
                }
            });
        });
    }

    /**
     * Sends at once and waits for the server; throws the {@code MailException} when it fails and
     * {@link IllegalStateException} when mail is not set up.
     */
    public void sendNow(String to, String subject, String text) {
        var server = settings.server().orElseThrow(() -> new IllegalStateException("mail is not set up"));
        transport.send(server, settings.password(), message(server, to, subject, text));
    }

    /** An absolute link to a path of this site, for mails; only when {@link #available()}. */
    public String link(String path) {
        return settings.server().map(server -> server.link(path)).orElseThrow();
    }

    private static SimpleMailMessage message(MailServer server, String to, String subject, String text) {
        var message = new SimpleMailMessage();
        message.setFrom(server.from());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        return message;
    }
}
