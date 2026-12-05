package com.javaboard.repository.board;

import com.javaboard.domain.board.BoardReport;
import com.javaboard.domain.board.ReportTarget;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface BoardReportRepository extends JpaRepository<BoardReport, Long> {

    boolean existsByTargetTypeAndTargetIdAndReporterId(ReportTarget targetType, Long targetId, Long reporterId);

    /** Reports of one board, or of all boards when {@code boardId} is null, in the page's order. */
    @Query("select r from BoardReport r where :boardId is null or r.boardId = :boardId")
    Page<BoardReport> page(@Param("boardId") Long boardId, Pageable pageable);

    /** {@code [targetType, targetId, count]} of each of these targets (ids of either type). */
    @Query("select r.targetType, r.targetId, count(r) from BoardReport r where r.targetId in :ids "
            + "group by r.targetType, r.targetId")
    List<Object[]> countByTargets(@Param("ids") Collection<Long> ids);
}
