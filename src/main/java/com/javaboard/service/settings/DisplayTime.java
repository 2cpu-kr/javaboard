package com.javaboard.service.settings;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.format.DateTimeFormatter;

/**
 * How the admin screens and API show a point in time: {@code yyyy-MM-dd HH:mm:ss} in the service's time zone
 * ({@link ServiceTimeZone}), not the server's.
 */
@Component
public class DisplayTime {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ServiceTimeZone timeZone;

    public DisplayTime(ServiceTimeZone timeZone) {
        this.timeZone = timeZone;
    }

    /** The formatted time, or {@code null} when there is none. */
    public String format(Instant time) {
        return time != null ? FORMAT.withZone(timeZone.zone()).format(time) : null;
    }
}
