package com.javaboard.service.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import com.javaboard.dto.audit.AdminAccessLogView;
import com.javaboard.repository.audit.AdminAccessLogRepository;
import com.javaboard.service.settings.AdminListSettings;
import com.javaboard.service.settings.DisplayTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Reads audit logs for the audit log screen and the dashboard. Writing them is {@link AuditRecorder}. */
@Service
public class AuditLogQueryService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private record CachedTotal(long total, Instant until) {
    }

    private final AdminAccessLogRepository repository;
    private final AdminListSettings listSettings;
    private final DisplayTime displayTime;
    private final Duration totalCacheTtl;
    private volatile CachedTotal cachedTotal;

    /**
     * @param totalCacheTtl how long the total number of logs is reused: counting the whole table gets slower as it
     *                      grows, and the total only feeds page numbers and the dashboard card
     */
    public AuditLogQueryService(AdminAccessLogRepository repository, AdminListSettings listSettings,
                                DisplayTime displayTime,
                                @Value("${javaboard.admin.audit-total-cache-ttl:30s}") Duration totalCacheTtl) {
        this.repository = repository;
        this.listSettings = listSettings;
        this.displayTime = displayTime;
        this.totalCacheTtl = totalCacheTtl;
    }

    /**
     * Returns one page (1-based) of audit logs, newest first. Page numbers below 1 are treated as 1.
     * The page size comes from the {@code admin.page_size} site setting.
     */
    @Transactional(readOnly = true)
    public Page<AdminAccessLogView> findPage(int page) {
        var pageable = PageRequest.of(Math.max(page, 1) - 1, listSettings.pageSize(), NEWEST_FIRST);
        // The rows are always current; the total (page numbers) may lag by up to the cache TTL.
        var content = repository.findPageContentBy(pageable).stream().map(this::toView).toList();
        return new PageImpl<>(content, pageable, countAll());
    }

    /** The {@code limit} most recent audit logs, newest first. */
    @Transactional(readOnly = true)
    public List<AdminAccessLogView> findRecent(int limit) {
        return repository.findPageContentBy(PageRequest.of(0, limit, NEWEST_FIRST)).stream().map(this::toView).toList();
    }

    /** Total number of logs, reused for {@code audit-total-cache-ttl}. */
    @Transactional(readOnly = true)
    public long countAll() {
        var now = Instant.now();
        var current = cachedTotal;
        if (current != null && now.isBefore(current.until())) {
            return current.total();
        }
        long total = repository.count();
        if (!totalCacheTtl.isZero()) {
            cachedTotal = new CachedTotal(total, now.plus(totalCacheTtl));
        }
        return total;
    }

    /** Number of logs created at or after {@code since} with the given outcome. */
    @Transactional(readOnly = true)
    public long countSince(Instant since, boolean success) {
        return repository.countBySuccessAndCreatedAtGreaterThanEqual(success, since);
    }

    private AdminAccessLogView toView(AdminAccessLog log) {
        boolean success = Boolean.TRUE.equals(log.getSuccess());
        return new AdminAccessLogView(log.getId(),
                log.getUser() != null ? log.getUser().getUsername() : null,
                log.getAction(), log.getPath(), log.getIpAddress(), success,
                success ? null : log.getDetail(),
                displayTime.format(log.getCreatedAt()));
    }
}
