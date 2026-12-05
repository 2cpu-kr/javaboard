package com.javaboard.domain.search;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/** The key of {@link DailySearchStat}: day, board and keyword (lower case, single spaces). */
@Embeddable
public class DailySearchStatId implements Serializable {

    @Column(name = "stat_date", nullable = false)
    private LocalDate statDate;

    @Column(name = "board_id", nullable = false)
    private Long boardId;

    @Column(nullable = false, length = 50)
    private String keyword;

    protected DailySearchStatId() {
    }

    public DailySearchStatId(LocalDate statDate, Long boardId, String keyword) {
        this.statDate = statDate;
        this.boardId = boardId;
        this.keyword = keyword;
    }

    public LocalDate getStatDate() { return statDate; }
    public Long getBoardId() { return boardId; }
    public String getKeyword() { return keyword; }

    @Override
    public boolean equals(Object other) {
        return other instanceof DailySearchStatId that && Objects.equals(statDate, that.statDate)
                && Objects.equals(boardId, that.boardId) && Objects.equals(keyword, that.keyword);
    }

    @Override
    public int hashCode() {
        return Objects.hash(statDate, boardId, keyword);
    }
}
