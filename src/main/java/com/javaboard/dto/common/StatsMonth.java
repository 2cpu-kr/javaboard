package com.javaboard.dto.common;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * The month a statistics screen shows (visitors, User-Agents): the requested one, or this month when none, unreadable
 * or in the future; the months before and after it ({@code next} is {@code null} for this month), its days up to today
 * and its year's months up to this month.
 */
public record StatsMonth(YearMonth month, YearMonth previous, YearMonth next, LocalDate today) {

    /** {@code requested} as {@code yyyy-MM}; anything else is this month. */
    public static StatsMonth of(String requested, LocalDate today) {
        return of(parse(requested), today);
    }

    public static StatsMonth of(YearMonth requested, LocalDate today) {
        var current = YearMonth.from(today);
        var chosen = requested == null || requested.isAfter(current) ? current : requested;
        return new StatsMonth(chosen, chosen.minusMonths(1), chosen.equals(current) ? null : chosen.plusMonths(1), today);
    }

    static YearMonth parse(String month) {
        try {
            return month == null || month.isBlank() ? null : YearMonth.parse(month.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public LocalDate firstDay() {
        return month.atDay(1);
    }

    /** The month's last day, or today in this month. */
    public LocalDate lastDay() {
        return next == null ? today : month.atEndOfMonth();
    }

    public List<LocalDate> days() {
        return firstDay().datesUntil(lastDay().plusDays(1)).toList();
    }

    public LocalDate yearStart() {
        return LocalDate.of(month.getYear(), 1, 1);
    }

    public LocalDate yearEnd() {
        return LocalDate.of(month.getYear(), 12, 31);
    }

    /** The months of the chosen month's year, up to this month. */
    public List<YearMonth> yearMonths() {
        var current = YearMonth.from(today);
        int last = month.getYear() == current.getYear() ? current.getMonthValue() : 12;
        var months = new ArrayList<YearMonth>();
        for (int m = 1; m <= last; m++) {
            months.add(YearMonth.of(month.getYear(), m));
        }
        return months;
    }

    /** Whether {@code day} is one of the shown month's days. */
    public boolean contains(LocalDate day) {
        return !day.isBefore(firstDay()) && !day.isAfter(lastDay());
    }
}
