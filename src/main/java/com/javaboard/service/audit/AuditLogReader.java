package com.javaboard.service.audit;

import com.javaboard.domain.audit.AuditLogEntry;
import com.javaboard.dto.audit.AuditLogFilter;
import com.javaboard.dto.audit.AuditLogView;
import com.javaboard.repository.audit.AuditLogRepository;
import com.javaboard.repository.common.TextMatch;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads one audit table for its admin screen and the dashboard: pages newest first, narrowed by an
 * {@link AuditLogFilter} (words in the account, IP, action and the table's own text, days, outcome), the most recent
 * rows, and the total (reused for a short while when nothing narrows the page). One subclass per table says how its
 * rows are shown. Writing is {@link AuditRecorder}.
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
        return findPage(AuditLogFilter.NONE, page);
    }

    /**
     * One page (1-based) newest first of the rows the filter keeps. Unfiltered, the rows are always current and the
     * total (page numbers) may lag by up to the cache TTL; filtered, the total is counted.
     */
    @Transactional(readOnly = true)
    public Page<AuditLogView> findPage(AuditLogFilter filter, int page) {
        var pageable = PageRequest.of(Math.max(page, 1) - 1, paging.listSettings.pageSize(), NEWEST_FIRST);
        if (filter.isEmpty()) {
            return new PageImpl<>(views(repository.findPageContentBy(pageable)), pageable, countAll());
        }
        var rows = repository.findAll(matching(filter), pageable);
        return new PageImpl<>(views(rows.getContent()), pageable, rows.getTotalElements());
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

    /** The table's own text attributes the words may be found in besides account, IP and action (e.g. a path). */
    protected List<String> searchedAttributes() {
        return List.of();
    }

    /** Adds this table's own conditions for the filter (e.g. the outcome); none by default. */
    protected void narrow(AuditLogFilter filter, Root<E> root, CriteriaBuilder cb, List<Predicate> conditions) {
    }

    /** The rows as shown; a table that shows names of other rows (e.g. boards) reads them once per page here. */
    protected List<AuditLogView> views(List<E> logs) {
        return logs.stream().map(this::toView).toList();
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

    private Specification<E> matching(AuditLogFilter filter) {
        var zone = paging.serviceTimeZone.zone();
        var words = filter.words();
        return (root, query, cb) -> {
            var conditions = new ArrayList<Predicate>();
            var user = userOf(root, query);
            if (filter.from() != null) {
                conditions.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.from().atStartOfDay(zone).toInstant()));
            }
            if (filter.to() != null) {
                conditions.add(cb.lessThan(root.get("createdAt"), filter.to().plusDays(1).atStartOfDay(zone).toInstant()));
            }
            if (!words.isEmpty()) {
                var places = new ArrayList<TextMatch.Place<E>>();
                places.add((r, q, builder, pattern) -> builder.like(builder.lower(user.get("username")), pattern, '\\'));
                places.add(TextMatch.attribute("ipAddress"));
                places.add(TextMatch.attribute("action"));
                searchedAttributes().forEach(name -> places.add(TextMatch.attribute(name)));
                conditions.add(TextMatch.everyWord(words, places).toPredicate(root, query, cb));
            }
            narrow(filter, root, cb, conditions);
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    /** The acting account: fetched with the page's rows (no lazy loading in the view), only joined when counting. */
    @SuppressWarnings("unchecked")
    private static <E> Join<E, ?> userOf(Root<E> root, CriteriaQuery<?> query) {
        var counting = Long.class.equals(query.getResultType()) || long.class.equals(query.getResultType());
        return counting ? root.join("user", JoinType.LEFT) : (Join<E, ?>) root.fetch("user", JoinType.LEFT);
    }

    private static String username(AuditLogEntry log) {
        return log.getUser() != null ? log.getUser().getUsername() : null;
    }

    private String createdAt(AuditLogEntry log) {
        return paging.displayTime.format(log.getCreatedAt());
    }
}
