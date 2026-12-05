package com.javaboard.service.analytics;

import com.javaboard.domain.analytics.DailyVisitStat;
import com.javaboard.domain.analytics.VisitLog;
import com.javaboard.domain.member.User;
import com.javaboard.repository.analytics.DailyVisitStatRepository;
import com.javaboard.repository.analytics.VisitLogRepository;
import com.javaboard.service.visitor.VisitorIdentity;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Writes a visitor's first visit of a day: a {@code visit_logs} row (unique per day and visitor, so other servers
 * cannot count the same visitor twice) and one more visitor on the day's {@code daily_visit_stats} row, together in
 * their own transaction, apart from the page request's. No database-specific upserts: the day's row is updated, or
 * inserted when there is none; a lost race is retried once.
 */
@Component
class VisitRecorder {

    private final VisitLogRepository logs;
    private final DailyVisitStatRepository stats;
    private final EntityManager entityManager;
    private final TransactionTemplate transaction;

    VisitRecorder(VisitLogRepository logs, DailyVisitStatRepository stats, EntityManager entityManager,
                  PlatformTransactionManager transactions) {
        this.logs = logs;
        this.stats = stats;
        this.entityManager = entityManager;
        this.transaction = new TransactionTemplate(transactions);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Counts the visitor on the day unless they were already counted (here or on another server). */
    void record(LocalDate day, VisitorIdentity visitor) {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                transaction.executeWithoutResult(status -> write(day, visitor));
                return;
            } catch (DataIntegrityViolationException alreadyCountedOrDayInserted) {
                Boolean counted = transaction.execute(status -> logs.existsByVisitDateAndVisitorKey(day, visitor.key()));
                if (Boolean.TRUE.equals(counted)) {
                    return;
                }
            }
        }
    }

    private void write(LocalDate day, VisitorIdentity visitor) {
        var user = visitor.member() ? entityManager.getReference(User.class, visitor.userId()) : null;
        // Only the hashed key and the member link are kept: no IP address, page, referrer or browser.
        entityManager.persist(new VisitLog(day, visitor.key(), user, null, null, null, null));
        entityManager.flush();
        long members = visitor.member() ? 1 : 0;
        if (stats.addVisitor(day, members, Instant.now()) == 0) {
            entityManager.persist(new DailyVisitStat(day, 1L, members));
            entityManager.flush();
        }
    }

    void removeLogsBefore(LocalDate day) {
        transaction.executeWithoutResult(status -> logs.deleteBefore(day));
    }
}
