package com.javaboard.service.settings;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * How the admin screens and API show a point in time: {@code yyyy-MM-dd HH:mm:ss} in the service's time zone
 * ({@link ServiceTimeZone}), not the server's; {@link #formatDate} gives only the day ({@code yyyy-MM-dd}).
 */
@Component
public class DisplayTime {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MONTH_DAY_FORMAT = DateTimeFormatter.ofPattern("MM-dd");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final ServiceTimeZone timeZone;

    public DisplayTime(ServiceTimeZone timeZone) {
        this.timeZone = timeZone;
    }

    /** The formatted time, or {@code null} when there is none. */
    public String format(Instant time) {
        return format(time, FORMAT);
    }

    /** The day of the time in the service time zone, e.g. {@code 2026-12-04}, or {@code null} when there is none. */
    public String formatDate(Instant time) {
        return format(time, DATE_FORMAT);
    }

    /**
     * A short time for lists: {@code HH:mm} today, {@code MM-dd} earlier this year, {@code yyyy-MM-dd} before that (all
     * in the service time zone), or {@code null} when there is none.
     */
    public String formatShort(Instant time) {
        if (time == null) {
            return null;
        }
        var zone = timeZone.zone();
        var day = time.atZone(zone).toLocalDate();
        var today = LocalDate.now(zone);
        if (day.equals(today)) {
            return format(time, TIME_FORMAT);
        }
        return format(time, day.getYear() == today.getYear() ? MONTH_DAY_FORMAT : DATE_FORMAT);
    }

    private String format(Instant time, DateTimeFormatter format) {
        return time != null ? format.withZone(timeZone.zone()).format(time) : null;
    }
}
