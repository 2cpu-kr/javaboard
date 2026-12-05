package com.javaboard.repository.common;

import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Adds to a counter row without database-specific upserts (statistics tables): run the update, or insert a new row
 * when it changed none; when the insert loses a race (another request or server inserted the row) the update is tried
 * again. Each step is its own transaction apart from the caller's, since a failed insert aborts a PostgreSQL
 * transaction.
 */
@Component
public class UpdateOrInsert {

    private final EntityManager entityManager;
    private final TransactionTemplate transaction;

    public UpdateOrInsert(EntityManager entityManager, PlatformTransactionManager transactions) {
        this.entityManager = entityManager;
        this.transaction = new TransactionTemplate(transactions);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * {@code update} returns the number of rows it changed; {@code newRow} makes the entity to insert instead. False
     * when neither could be written (e.g. the row's parent no longer exists).
     */
    public boolean apply(IntSupplier update, Supplier<?> newRow) {
        if (update(update)) {
            return true;
        }
        try {
            transaction.executeWithoutResult(status -> {
                entityManager.persist(newRow.get());
                entityManager.flush();
            });
            return true;
        } catch (DataIntegrityViolationException rowAppearedOrParentGone) {
            return update(update);
        }
    }

    private boolean update(IntSupplier update) {
        Integer updated = transaction.execute(status -> update.getAsInt());
        return updated != null && updated > 0;
    }
}
