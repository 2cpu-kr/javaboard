package com.javaboard.service.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Sends the site's plain-text mails through SMTP ({@link MailSettings}). Sending happens on a background thread, so a
 * page answers equally fast whether or not a mail went out (account recovery must not tell who is a member), and a
 * slow or failing mail server never holds a request or a database connection. Failures are logged without the
 * address or the content (property {@code javaboard.mail.async=false} sends at once, for tests).
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final MailSettings settings;
    private final ObjectProvider<JavaMailSender> sender;
    private final Executor executor;

    public MailService(MailSettings settings, ObjectProvider<JavaMailSender> sender,
                       @Value("${javaboard.mail.async:true}") boolean async) {
        this.settings = settings;
        this.sender = sender;
        this.executor = async ? Executors.newSingleThreadExecutor(Thread.ofVirtual().name("mail-", 0).factory())
                : Runnable::run;
    }

    public boolean available() {
        return settings.configured() && sender.getIfAvailable() != null;
    }

    /** Queues a plain-text mail; does nothing when mail is not set up. */
    public void send(String to, String subject, String text) {
        var mailSender = sender.getIfAvailable();
        if (!settings.configured() || mailSender == null) {
            return;
        }
        var message = new SimpleMailMessage();
        message.setFrom(settings.from());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        executor.execute(() -> {
            try {
                mailSender.send(message);
            } catch (MailException | IllegalStateException e) {
                log.warn("Sending a mail failed: {}", e.getClass().getSimpleName());
            }
        });
    }

    /** An absolute link to a path of this site, for mails; only when {@link #available()}. */
    public String link(String path) {
        return settings.link(path);
    }
}
