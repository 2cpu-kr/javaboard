package com.javaboard.repository.search;

import com.javaboard.domain.search.SearchLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface SearchLogRepository extends JpaRepository<SearchLog, Long> {

    /** The newest searches from {@code from} (inclusive) to {@code to} (exclusive), in one board or all ({@code null}). */
    @Query("select s from SearchLog s where s.createdAt >= :from and s.createdAt < :to "
            + "and (:boardId is null or s.boardId = :boardId) order by s.id desc")
    List<SearchLog> recent(Instant from, Instant to, Long boardId, Pageable pageable);

    @Query("select count(s) from SearchLog s where s.createdAt >= :from and s.createdAt < :to "
            + "and (:boardId is null or s.boardId = :boardId)")
    long countBetween(Instant from, Instant to, Long boardId);

    @Modifying
    @Query("delete from SearchLog s where s.createdAt < :before")
    int deleteBefore(Instant before);
}
