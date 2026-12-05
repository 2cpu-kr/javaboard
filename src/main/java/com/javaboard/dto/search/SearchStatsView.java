package com.javaboard.dto.search;

import java.time.LocalDate;
import java.util.List;

/**
 * The search statistics screen: the period and board chosen, popular keywords (people per keyword) and the newest
 * searches of the period (kept {@code retentionDays} days).
 */
public record SearchStatsView(LocalDate from, LocalDate to, Long boardId, List<Board> boards, long searches,
                              List<Keyword> popular, long popularMax, List<Search> recent, int retentionDays) {

    /** A board to choose; {@code group} is its board group's name. */
    public record Board(Long id, String name, String group) {
    }

    public record Keyword(int rank, String keyword, long people) {
    }

    public record Search(String time, String board, String field, String keyword, boolean member) {
    }
}
