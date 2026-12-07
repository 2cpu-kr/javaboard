package com.javaboard.domain.board;

import java.time.Duration;
import java.time.Instant;

/**
 * How long a board marks posts and comments as new ("N"): hours from when they were written, 0 for never.
 */
public record NewMark(int hours) {

    public static final int DEFAULT_HOURS = 24;
    /** At most a year. */
    public static final int MAX_HOURS = 8760;
    public static final NewMark DEFAULT = new NewMark(DEFAULT_HOURS);

    public NewMark {
        if (hours < 0 || hours > MAX_HOURS) {
            throw new IllegalArgumentException("new mark hours must be 0.." + MAX_HOURS);
        }
    }

    /** Whether something written at that time is still new at {@code now}. */
    public boolean shows(Instant writtenAt, Instant now) {
        return hours > 0 && writtenAt != null && writtenAt.isAfter(now.minus(Duration.ofHours(hours)));
    }
}
