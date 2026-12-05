package com.javaboard.dto.analytics;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * The visitor statistics screen: the headline numbers, every day of the chosen month and every month of its year.
 *
 * @param busiestDay the day with the most visitors so far, or {@code null} before the first visitor
 * @param next       the month after the chosen one, or {@code null} when that is in the future
 */
public record VisitStatsView(long today, long yesterday, long thisMonth, long total, LocalDate busiestDay,
                             long busiestDayVisitors, YearMonth month, YearMonth previous, YearMonth next,
                             List<Row> days, long monthTotal, long monthMax, List<Row> months, long yearTotal,
                             long yearMax, boolean shownInSidebar) {

    /** One day or one month: its label, visitors and signed-in members among them. */
    public record Row(String label, long visitors, long members) {
    }
}
