package com.javaboard.service.app.push;

import java.util.Map;

/**
 * Delivers one push message to one device. {@link FcmPushSender} when Firebase Cloud Messaging is set up
 * ({@code JAVABOARD_FCM_CREDENTIALS_FILE}), otherwise {@link NoPushSender}.
 */
public interface AppPushSender {

    /** What happened to a message. {@code GONE}: the token no longer belongs to an app install (forget it). */
    enum Result { SENT, GONE, FAILED }

    /** Whether pushes go anywhere (the app may say so in its settings). */
    boolean configured();

    Result send(String token, String title, String text, Map<String, String> data);
}
