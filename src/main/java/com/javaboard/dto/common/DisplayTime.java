package com.javaboard.dto.common;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** How the admin screens and API show a point in time: {@code yyyy-MM-dd HH:mm:ss} in the server time zone. */
public final class DisplayTime {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private DisplayTime() {
    }

    /** The formatted time, or {@code null} when there is none. */
    public static String format(Instant time) {
        return time != null ? FORMAT.format(time) : null;
    }
}
