package com.javaboard.service.presence;

import com.javaboard.repository.common.NewTransaction;
import com.javaboard.domain.presence.CurrentVisitor;
import com.javaboard.repository.presence.CurrentVisitorRepository;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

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
    private final NewTransaction transaction;

    DatabasePresenceStore(CurrentVisitorRepository visitors, EntityManager entityManager,
                          NewTransaction transaction) {
        this.visitors = visitors;
        this.entityManager = entityManager;
        this.transaction = transaction;
    }

    @Override
    public void touch(String visitorKey, Instant at) {
        if (update(visitorKey, at)) {
            return;
        }
        try {
            transaction.run(() -> {
                entityManager.persist(new CurrentVisitor(visitorKey, at));
                entityManager.flush();
            });
        } catch (DataIntegrityViolationException insertedMeanwhile) {
            update(visitorKey, at);
        }
    }

    private boolean update(String visitorKey, Instant at) {
        Integer updated = transaction.get(() -> visitors.touch(visitorKey, at));
        return updated != null && updated > 0;
    }

    @Override
    public long countSince(Instant since) {
        Long count = transaction.get(() -> visitors.countSince(since));
        return count == null ? 0 : count;
    }

    @Override
    public void removeBefore(Instant before) {
        transaction.run(() -> visitors.deleteBefore(before));
    }
}
