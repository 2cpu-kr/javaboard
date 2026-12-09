package com.javaboard.repository.common;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Runs work in a transaction of its own ({@code REQUIRES_NEW}), committed when the work returns, whether or not a
 * transaction is open around it: records written after a page's own work (visits, search and download logs, counters)
 * so that their failure or their row locks never touch the page's transaction, and work started after a commit, where
 * the old transaction can no longer write.
 */
@Component
public class NewTransaction {

    private final TransactionTemplate template;

    public NewTransaction(PlatformTransactionManager transactions) {
        this.template = new TransactionTemplate(transactions);
        this.template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Runs {@code work} and commits it, or rolls it back when it throws. */
    public void run(Runnable work) {
        template.executeWithoutResult(status -> work.run());
    }

    /** Runs {@code work}, commits it and returns its result. */
    public <T> T get(Supplier<T> work) {
        return template.execute(status -> work.get());
    }
}
