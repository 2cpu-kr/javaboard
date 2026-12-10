package com.javaboard.service.app.push;

import java.util.Map;

/** Push is not set up: nothing is sent (the notifications are still on the notifications list). */
public class NoPushSender implements AppPushSender {

    @Override
    public boolean configured() {
        return false;
    }

    @Override
    public Result send(String token, String title, String text, Map<String, String> data) {
        return Result.FAILED;
    }
}
