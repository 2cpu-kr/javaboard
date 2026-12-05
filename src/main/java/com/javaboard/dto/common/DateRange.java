package com.javaboard.dto.common;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A period of whole days for statistics screens, both ends included. */
public record DateRange(LocalDate from, LocalDate to) {

    /**
     * The period asked for: a missing {@code to} is {@code today}, a missing {@code from} makes it the last
     * {@code defaultDays} days, swapped ends are put in order, and a period longer than {@code maxDays} keeps its last
     * {@code maxDays} days.
     */
    public static DateRange of(LocalDate from, LocalDate to, LocalDate today, int defaultDays, int maxDays) {
        var end = to != null ? to : today;
        var start = from != null ? from : end.minusDays(defaultDays - 1);
        if (start.isAfter(end)) {
            var swap = start;
            start = end;
            end = swap;
        }
        if (ChronoUnit.DAYS.between(start, end) >= maxDays) {
            start = end.minusDays(maxDays - 1);
        }
        return new DateRange(start, end);
    }
}
