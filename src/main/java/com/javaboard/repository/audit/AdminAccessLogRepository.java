package com.javaboard.repository.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface AdminAccessLogRepository extends JpaRepository<AdminAccessLog, Long> {

    /**
     * One page of logs together with the acting user (no lazy loading in the view), without a count query:
     * the caller takes the total from a short-lived cache.
     */
    @EntityGraph(attributePaths = "user")
    List<AdminAccessLog> findPageContentBy(Pageable pageable);

    long countBySuccessAndCreatedAtGreaterThanEqual(Boolean success, Instant since);
}
