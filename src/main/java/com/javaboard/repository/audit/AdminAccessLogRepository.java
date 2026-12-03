package com.javaboard.repository.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface AdminAccessLogRepository extends JpaRepository<AdminAccessLog, Long> {

    /** Loads a page of logs together with the acting user, so the view needs no lazy loading. */
    @EntityGraph(attributePaths = "user")
    Page<AdminAccessLog> findAllBy(Pageable pageable);

    long countBySuccessAndCreatedAtGreaterThanEqual(Boolean success, Instant since);
}
