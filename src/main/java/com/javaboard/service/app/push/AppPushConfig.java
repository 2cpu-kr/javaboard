package com.javaboard.service.app.push;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.time.Clock;

/**
 * Picks the push sender: Firebase Cloud Messaging when {@code javaboard.push.fcm.credentials-file}
 * ({@code JAVABOARD_FCM_CREDENTIALS_FILE}) names a service account key file, nothing otherwise. A file that cannot be
 * read stops the server at start, so a wrong path is noticed.
 */
@Configuration
public class AppPushConfig {

    private static final Logger log = LoggerFactory.getLogger(AppPushConfig.class);

    @Bean
    AppPushSender appPushSender(@Value("${javaboard.push.fcm.credentials-file:}") String credentialsFile,
                                @Value("${javaboard.push.fcm.api-base:https://fcm.googleapis.com}") String apiBase)
            throws Exception {
        if (credentialsFile == null || credentialsFile.isBlank()) {
            log.info("App push is off (JAVABOARD_FCM_CREDENTIALS_FILE is not set)");
            return new NoPushSender();
        }
        return new FcmPushSender(Path.of(credentialsFile.strip()), apiBase, Clock.systemUTC());
    }
}
