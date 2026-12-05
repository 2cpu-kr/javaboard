package com.javaboard.service.analytics;

import com.javaboard.domain.analytics.DailyVisitStat;
import com.javaboard.dto.common.StatsMonth;
import com.javaboard.dto.analytics.VisitStatsView;
import com.javaboard.repository.analytics.DailyVisitStatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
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

    /** The statistics with the days of {@code month} ({@code yyyy-MM}; this month when missing, unreadable or in the future). */
    @Transactional(readOnly = true)
    public VisitStatsView stats(String month) {
        var today = dailyVisitors.today();
        var shown = StatsMonth.of(month, today);
        var current = YearMonth.from(today);

        var yearRows = byDate(stats.findByStatDateBetweenOrderByStatDateAsc(shown.yearStart(), shown.yearEnd()));
        var days = shown.days().stream().map(day -> {
            var stat = yearRows.get(day);
            return new VisitStatsView.Row(day.toString(), visitors(stat), members(stat));
        }).toList();
        var months = shown.yearMonths().stream().map(ym -> {
            var inMonth = yearRows.values().stream().filter(stat -> YearMonth.from(stat.getStatDate()).equals(ym)).toList();
            return new VisitStatsView.Row(ym.toString(), inMonth.stream().mapToLong(VisitStatsQueryService::visitors).sum(),
                    inMonth.stream().mapToLong(VisitStatsQueryService::members).sum());
        }).toList();

        var busiest = stats.findFirstByOrderByUniqueVisitorsDescStatDateDesc();
        return new VisitStatsView(stats.sumBetween(today, today), stats.sumBetween(today.minusDays(1), today.minusDays(1)),
                stats.sumBetween(current.atDay(1), today), stats.sumAll(),
                busiest != null ? busiest.getStatDate() : null, busiest != null ? busiest.getUniqueVisitors() : 0,
                shown.month(), shown.previous(), shown.next(),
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
