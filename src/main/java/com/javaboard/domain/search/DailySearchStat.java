package com.javaboard.domain.search;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** How many people searched a keyword in a board on a day of the storage time zone (V15 {@code daily_search_stats}). */
@Entity
@Table(name = "daily_search_stats")
public class DailySearchStat {

    @EmbeddedId
    private DailySearchStatId id;

    @Column(name = "search_count", nullable = false)
    private Long searchCount = 0L;

    protected DailySearchStat() {
    }

    public DailySearchStat(LocalDate statDate, Long boardId, String keyword, long searchCount) {
        this.id = new DailySearchStatId(statDate, boardId, keyword);
        this.searchCount = searchCount;
    }

    public LocalDate getStatDate() { return id.getStatDate(); }
    public Long getBoardId() { return id.getBoardId(); }
    public String getKeyword() { return id.getKeyword(); }
    public long getSearchCount() { return searchCount; }
}
