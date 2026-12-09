package com.javaboard.repository.audit;

import com.javaboard.domain.audit.AuditLogEntry;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;

/** What every audit table's repository offers its log screen. */
@NoRepositoryBean
public interface AuditLogRepository<E extends AuditLogEntry> extends JpaRepository<E, Long>, JpaSpecificationExecutor<E> {

    /**
     * One page of logs together with the acting user (no lazy loading in the view), without a count query:
     * the caller takes the total from a short-lived cache.
     */
    @EntityGraph(attributePaths = "user")
    List<E> findPageContentBy(Pageable pageable);
}
