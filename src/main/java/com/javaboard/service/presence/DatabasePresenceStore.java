package com.javaboard.service.presence;

import com.javaboard.domain.presence.CurrentVisitor;
import com.javaboard.repository.presence.CurrentVisitorRepository;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;

/**
 * Current visitors in the {@code current_visitors} table, without database-specific upserts: update the row, else
 * insert it, and update again when another request inserted it first. Each step is its own transaction, apart from
 * the page request's, since a failed insert aborts a PostgreSQL transaction.
 */
@Component
@ConditionalOnProperty(name = "javaboard.presence.store", havingValue = "db", matchIfMissing = true)
class DatabasePresenceStore implements PresenceStore {

    private final CurrentVisitorRepository visitors;
    private final EntityManager entityManager;
    private final TransactionTemplate transaction;

    DatabasePresenceStore(CurrentVisitorRepository visitors, EntityManager entityManager,
                          PlatformTransactionManager transactions) {
        this.visitors = visitors;
        this.entityManager = entityManager;
        this.transaction = new TransactionTemplate(transactions);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public void touch(String visitorKey, Instant at) {
        if (update(visitorKey, at)) {
            return;
        }
        try {
            transaction.executeWithoutResult(status -> {
                entityManager.persist(new CurrentVisitor(visitorKey, at));
                entityManager.flush();
            });
        } catch (DataIntegrityViolationException insertedMeanwhile) {
            update(visitorKey, at);
        }
    }

    private boolean update(String visitorKey, Instant at) {
        Integer updated = transaction.execute(status -> visitors.touch(visitorKey, at));
        return updated != null && updated > 0;
    }

    @Override
    public long countSince(Instant since) {
        Long count = transaction.execute(status -> visitors.countSince(since));
        return count == null ? 0 : count;
    }

    @Override
    public void removeBefore(Instant before) {
        transaction.executeWithoutResult(status -> visitors.deleteBefore(before));
    }
}
