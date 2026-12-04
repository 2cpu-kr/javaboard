package com.javaboard.service.member;

import jakarta.persistence.EntityManager;

import java.util.List;

/**
 * Removes or detaches one module's rows that point at a member who is being purged for good
 * ({@link MemberPurgeService}). Each module that stores rows linked to {@code users} provides one, so purging needs
 * no change when a module is added. Runs in the purge's transaction, before the {@code users} row is deleted.
 * Rows are handled explicitly instead of through the database's ON DELETE rules, so every database behaves the same.
 */
public interface MemberDataCleaner {

    /** The entities whose rows this cleaner deletes or detaches (checked by a test against the JPA model). */
    List<Class<?>> entities();

    void clean(Long userId);

    /** Runs each JPQL bulk statement with {@code :id} bound to the user id. */
    static void execute(EntityManager entityManager, Long userId, String... statements) {
        for (var jpql : statements) {
            entityManager.createQuery(jpql).setParameter("id", userId).executeUpdate();
        }
    }
}
