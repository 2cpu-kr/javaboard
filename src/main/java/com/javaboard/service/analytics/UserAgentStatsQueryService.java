package com.javaboard.service.analytics;

import com.javaboard.config.StorageTimeZone;
import com.javaboard.dto.analytics.AgentDayTotal;
import com.javaboard.dto.analytics.AgentStatsView;
import com.javaboard.dto.common.StatsMonth;
import com.javaboard.repository.analytics.UserAgentDailyStatRepository;
import com.javaboard.service.block.UserAgentRules;
import com.javaboard.service.visitor.VisitorAgent;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reads the User-Agent statistics for the admin screen; days without requests show as 0. Counts still in memory
 * ({@link UserAgentCounter}, written every minute) are not shown yet.
 */
@Service
public class UserAgentStatsQueryService {

    public static final int TOP_AGENTS = 100;

    private final UserAgentDailyStatRepository stats;
    private final UserAgentRules rules;
    private final StorageTimeZone storageTimeZone;

    public UserAgentStatsQueryService(UserAgentDailyStatRepository stats, UserAgentRules rules,
                                      StorageTimeZone storageTimeZone) {
        this.stats = stats;
        this.rules = rules;
        this.storageTimeZone = storageTimeZone;
    }

    /**
     * {@code month} as {@code yyyy-MM} (this month when missing, unreadable or in the future); {@code day} as
     * {@code yyyy-MM-dd} within that month narrows the top list to one day.
     */
    @Transactional(readOnly = true)
    public AgentStatsView stats(String month, String day) {
        var shown = StatsMonth.of(month, LocalDate.now(storageTimeZone.zone()));
        var chosenDay = parseDay(day);
        if (chosenDay != null && !shown.contains(chosenDay)) {
            chosenDay = null;
        }
        var yearRows = stats.dailyTotals(shown.yearStart(), shown.yearEnd()).stream()
                .collect(Collectors.toMap(AgentDayTotal::day, Function.identity()));
        var days = shown.days().stream().map(date -> dayRow(date, yearRows.get(date))).toList();
        var months = shown.yearMonths().stream().map(ym -> monthRow(ym, yearRows)).toList();

        var from = chosenDay != null ? chosenDay : shown.firstDay();
        var to = chosenDay != null ? chosenDay : shown.lastDay();
        var currentRules = rules.rules();
        var agents = stats.topAgents(from, to, PageRequest.of(0, TOP_AGENTS)).stream()
                .map(agent -> new AgentStatsView.Agent(agent.userAgent(), agent.requests(), agent.blocked(),
                        VisitorAgent.isRobot(agent.userAgent()), rule(currentRules, agent.userAgent())))
                .toList();
        var monthAgents = stats.countAgents(shown.firstDay(), shown.lastDay());
        return new AgentStatsView(shown, chosenDay, days, total(shown.month().toString(), days, monthAgents),
                max(days), months, max(months), total(String.valueOf(shown.month().getYear()), months,
                stats.countAgents(shown.yearStart(), shown.yearEnd())),
                agents, chosenDay != null ? stats.countAgents(from, to) : monthAgents);
    }

    private String rule(List<String> currentRules, String userAgent) {
        if (userAgent.isEmpty()) {
            return rules.blocksEmpty() ? UserAgentRules.EMPTY_RULE : null;
        }
        return UserAgentRules.matching(currentRules, userAgent).orElse(null);
    }

    private static AgentStatsView.Row dayRow(LocalDate date, AgentDayTotal total) {
        return total == null ? new AgentStatsView.Row(date.toString(), 0, 0, 0)
                : new AgentStatsView.Row(date.toString(), total.requests(), total.blocked(), total.agents());
    }

    private AgentStatsView.Row monthRow(YearMonth month, Map<LocalDate, AgentDayTotal> yearRows) {
        var inMonth = yearRows.values().stream().filter(total -> YearMonth.from(total.day()).equals(month)).toList();
        long agents = inMonth.isEmpty() ? 0 : stats.countAgents(month.atDay(1), month.atEndOfMonth());
        return new AgentStatsView.Row(month.toString(), inMonth.stream().mapToLong(AgentDayTotal::requests).sum(),
                inMonth.stream().mapToLong(AgentDayTotal::blocked).sum(), agents);
    }

    private static AgentStatsView.Row total(String label, List<AgentStatsView.Row> rows, long agents) {
        return new AgentStatsView.Row(label, rows.stream().mapToLong(AgentStatsView.Row::requests).sum(),
                rows.stream().mapToLong(AgentStatsView.Row::blocked).sum(), agents);
    }

    private static long max(List<AgentStatsView.Row> rows) {
        return rows.stream().mapToLong(AgentStatsView.Row::requests).max().orElse(0);
    }

    private static LocalDate parseDay(String day) {
        try {
            return day == null || day.isBlank() ? null : LocalDate.parse(day.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
