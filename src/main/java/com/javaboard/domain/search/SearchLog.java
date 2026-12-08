package com.javaboard.domain.search;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One board search (V15 {@code search_logs}): the board, where it looked, the words and whether a member searched.
 * Nothing identifies the person.
 */
@Entity
@Table(name = "search_logs")
public class SearchLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "board_id", nullable = false)
    private Long boardId;

    @Column(name = "search_field", nullable = false, length = 20)
    private String searchField;

    @Column(nullable = false, length = 50)
    private String keyword;

    @Column(name = "is_member", nullable = false)
    private Boolean member;

    /** Results the search found ({@code null}: recorded before V42). */
    @Column(name = "result_count")
    private Integer resultCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SearchLog() {
    }

    public SearchLog(Long boardId, String searchField, String keyword, boolean member, long resultCount) {
        this.boardId = boardId;
        this.searchField = searchField;
        this.keyword = keyword;
        this.member = member;
        this.resultCount = (int) Math.min(resultCount, Integer.MAX_VALUE);
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getBoardId() { return boardId; }
    public String getSearchField() { return searchField; }
    public String getKeyword() { return keyword; }
    public boolean isMember() { return Boolean.TRUE.equals(member); }
    public Integer getResultCount() { return resultCount; }
    public Instant getCreatedAt() { return createdAt; }
}
