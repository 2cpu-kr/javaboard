package com.javaboard.repository.analytics;

import com.javaboard.domain.analytics.VisitLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface VisitLogRepository extends JpaRepository<VisitLog, Long> {

    boolean existsByVisitDateAndVisitorKey(LocalDate visitDate, String visitorKey);

    @Modifying
    @Query("delete from VisitLog v where v.visitDate < :before")
    int deleteBefore(@Param("before") LocalDate before);
}
