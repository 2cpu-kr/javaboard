package com.javaboard.service.analytics;

import com.javaboard.domain.analytics.DailyVisitStat;
import com.javaboard.dto.analytics.VisitStatsView;
import com.javaboard.repository.analytics.DailyVisitStatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reads the daily visitor totals for the admin screen; days without visitors show as 0. */
@Service
public class VisitStatsQueryService {

    private final DailyVisitStatRepository stats;
    private final DailyVisitors dailyVisitors;

    public VisitStatsQueryService(DailyVisitStatRepository stats, DailyVisitors dailyVisitors) {
        this.stats = stats;
        this.dailyVisitors = dailyVisitors;
    }

    /** The statistics with the days of {@code month} (this month when {@code null} or in the future). */
    @Transactional(readOnly = true)
    public VisitStatsView stats(YearMonth month) {
        var today = dailyVisitors.today();
        var current = YearMonth.from(today);
        var chosen = month == null || month.isAfter(current) ? current : month;

        var yearRows = byDate(stats.findByStatDateBetweenOrderByStatDateAsc(LocalDate.of(chosen.getYear(), 1, 1),
                LocalDate.of(chosen.getYear(), 12, 31)));
        var days = new ArrayList<VisitStatsView.Row>();
        var lastDay = chosen.equals(current) ? today : chosen.atEndOfMonth();
        for (var day = chosen.atDay(1); !day.isAfter(lastDay); day = day.plusDays(1)) {
            var stat = yearRows.get(day);
            days.add(new VisitStatsView.Row(day.toString(), visitors(stat), members(stat)));
        }
        var months = new ArrayList<VisitStatsView.Row>();
        int lastMonth = chosen.getYear() == current.getYear() ? current.getMonthValue() : 12;
        for (int m = 1; m <= lastMonth; m++) {
            var ym = YearMonth.of(chosen.getYear(), m);
            var inMonth = yearRows.values().stream().filter(stat -> YearMonth.from(stat.getStatDate()).equals(ym)).toList();
            months.add(new VisitStatsView.Row(ym.toString(), inMonth.stream().mapToLong(VisitStatsQueryService::visitors).sum(),
                    inMonth.stream().mapToLong(VisitStatsQueryService::members).sum()));
        }

        var busiest = stats.findFirstByOrderByUniqueVisitorsDescStatDateDesc();
        return new VisitStatsView(stats.sumBetween(today, today), stats.sumBetween(today.minusDays(1), today.minusDays(1)),
                stats.sumBetween(current.atDay(1), today), stats.sumAll(),
                busiest != null ? busiest.getStatDate() : null, busiest != null ? busiest.getUniqueVisitors() : 0,
                chosen, chosen.minusMonths(1), chosen.equals(current) ? null : chosen.plusMonths(1),
                days, sum(days), max(days), months, sum(months), max(months), dailyVisitors.shownInSidebar());
    }

    private static Map<LocalDate, DailyVisitStat> byDate(List<DailyVisitStat> rows) {
        return rows.stream().collect(Collectors.toMap(DailyVisitStat::getStatDate, Function.identity()));
    }

    private static long visitors(DailyVisitStat stat) {
        return stat == null ? 0 : stat.getUniqueVisitors();
    }

    private static long members(DailyVisitStat stat) {
        return stat == null ? 0 : stat.getLoggedInVisitors();
    }

    private static long sum(List<VisitStatsView.Row> rows) {
        return rows.stream().mapToLong(VisitStatsView.Row::visitors).sum();
    }

    private static long max(List<VisitStatsView.Row> rows) {
        return rows.stream().mapToLong(VisitStatsView.Row::visitors).max().orElse(0);
    }
}
