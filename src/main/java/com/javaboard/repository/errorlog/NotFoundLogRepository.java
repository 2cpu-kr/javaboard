package com.javaboard.repository.errorlog;

import com.javaboard.domain.errorlog.NotFoundLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;

public interface NotFoundLogRepository extends JpaRepository<NotFoundLog, Long> {

    /** Adds {@code hits} to the address's row of the month, with the latest path, browser and time. */
    @Modifying
    @Query("""
            update NotFoundLog n set n.hitCount = n.hitCount + :hits, n.lastPath = :path, n.userAgent = :userAgent,
                   n.lastSeenAt = :lastSeen
            where n.ipAddress = :ip and n.monthStart = :month""")
    int addHits(@Param("ip") String ipAddress, @Param("month") LocalDate monthStart, @Param("hits") long hits,
                @Param("path") String lastPath, @Param("userAgent") String userAgent,
                @Param("lastSeen") Instant lastSeenAt);

    Page<NotFoundLog> findByMonthStartOrderByHitCountDescLastSeenAtDesc(LocalDate monthStart, Pageable page);
}
