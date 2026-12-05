package com.javaboard.service.audit;

import com.javaboard.domain.audit.AuditLogEntry;
import com.javaboard.dto.audit.AuditLogView;
import com.javaboard.repository.audit.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Reads one audit table for its admin screen and the dashboard: pages newest first, the most recent rows, and the
 * total (reused for a short while). One subclass per table says how its rows are shown. Writing is {@link AuditRecorder}.
 */
public abstract class AuditLogReader<E extends AuditLogEntry> {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private record CachedTotal(long total, Instant until) {
    }

    private final AuditLogRepository<E> repository;
    private final AuditLogPaging paging;
    private volatile CachedTotal cachedTotal;

    protected AuditLogReader(AuditLogRepository<E> repository, AuditLogPaging paging) {
        this.repository = repository;
        this.paging = paging;
    }

    /** One page (1-based, below 1 means 1) newest first; rows per page come from {@code admin.page_size}. */
    @Transactional(readOnly = true)
    public Page<AuditLogView> findPage(int page) {
        var pageable = PageRequest.of(Math.max(page, 1) - 1, paging.listSettings.pageSize(), NEWEST_FIRST);
        // The rows are always current; the total (page numbers) may lag by up to the cache TTL.
        return new PageImpl<>(views(repository.findPageContentBy(pageable)), pageable, countAll());
    }

    /** The {@code limit} most recent rows, newest first. */
    @Transactional(readOnly = true)
    public List<AuditLogView> findRecent(int limit) {
        return views(repository.findPageContentBy(PageRequest.of(0, limit, NEWEST_FIRST)));
    }

    /** Number of rows, reused for {@code audit-total-cache-ttl}. */
    @Transactional(readOnly = true)
    public long countAll() {
        var now = Instant.now();
        var current = cachedTotal;
        if (current != null && now.isBefore(current.until())) {
            return current.total();
        }
        long total = repository.count();
        if (!paging.totalCacheTtl.equals(Duration.ZERO)) {
            cachedTotal = new CachedTotal(total, now.plus(paging.totalCacheTtl));
        }
        return total;
    }

    /** The row as shown, through one of the {@code view} methods with the parts this table has. */
    protected abstract AuditLogView toView(E log);

    /** A row of a table whose rows are all done changes (no outcome column). */
    protected AuditLogView view(E log, String target) {
        return new AuditLogView(log.getId(), username(log), log.getAction(), target, log.getIpAddress(), null, null,
                createdAt(log));
    }

    /** A row with an outcome: a refused one shows its reason code. */
    protected AuditLogView view(E log, String target, boolean success) {
        return new AuditLogView(log.getId(), username(log), log.getAction(), target, log.getIpAddress(), success,
                success ? null : log.getDetail(), createdAt(log));
    }

    private List<AuditLogView> views(List<E> logs) {
        return logs.stream().map(this::toView).toList();
    }

    private static String username(AuditLogEntry log) {
        return log.getUser() != null ? log.getUser().getUsername() : null;
    }

    private String createdAt(AuditLogEntry log) {
        return paging.displayTime.format(log.getCreatedAt());
    }
}
