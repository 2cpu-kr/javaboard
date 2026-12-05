package com.javaboard.repository.analytics;

import com.javaboard.domain.analytics.DailyVisitStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface DailyVisitStatRepository extends JpaRepository<DailyVisitStat, LocalDate> {

    /** Adds one visitor (and one member when {@code members} is 1) to a day; 0 when the day has no row yet. */
    @Modifying
    @Query("update DailyVisitStat s set s.uniqueVisitors = s.uniqueVisitors + 1, "
            + "s.loggedInVisitors = s.loggedInVisitors + :members, s.updatedAt = :now where s.statDate = :day")
    int addVisitor(@Param("day") LocalDate day, @Param("members") long members, @Param("now") Instant now);

    List<DailyVisitStat> findByStatDateBetweenOrderByStatDateAsc(LocalDate from, LocalDate to);

    @Query("select coalesce(sum(s.uniqueVisitors), 0) from DailyVisitStat s where s.statDate between :from and :to")
    long sumBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select coalesce(sum(s.uniqueVisitors), 0) from DailyVisitStat s")
    long sumAll();

    DailyVisitStat findFirstByOrderByUniqueVisitorsDescStatDateDesc();
}
