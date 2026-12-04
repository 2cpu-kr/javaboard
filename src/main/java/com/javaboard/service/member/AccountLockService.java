package com.javaboard.service.member;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Locks an account for a while after repeated failed sign-ins, using {@code users.failed_login_count} and
 * {@code users.locked_until}. Kept in the database, so a lock holds across restarts and server instances.
 * Direct updates, so {@code updated_at} is not touched: a failed sign-in is not a change to the account.
 * Unknown usernames have no row and are left to the per-address limit.
 */
@Service
public class AccountLockService {

    private final EntityManager entityManager;

    public AccountLockService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** Whether the account is locked at {@code now}. */
    @Transactional(readOnly = true)
    public boolean isLocked(String username, Instant now) {
        if (username == null || username.isBlank()) {
            return false;
        }
        // A count, not a select of locked_until: that column is null for almost every account.
        return entityManager.createQuery(
                        "select count(u) from User u where u.username = :username and u.lockedUntil > :now", Long.class)
                .setParameter("username", username)
                .setParameter("now", now)
                .getSingleResult() > 0;
    }

    /**
     * Counts a failed sign-in. On reaching {@code maxFailures} consecutive failures the account is locked until
     * {@code lockUntil} and the count starts again.
     */
    @Transactional
    public void recordFailure(String username, int maxFailures, Instant lockUntil) {
        if (username == null || username.isBlank()) {
            return;
        }
        int counted = entityManager.createQuery(
                        "update User u set u.failedLoginCount = u.failedLoginCount + 1 where u.username = :username")
                .setParameter("username", username)
                .executeUpdate();
        if (counted == 0) {
            return;
        }
        entityManager.createQuery("update User u set u.lockedUntil = :until, u.failedLoginCount = 0 "
                        + "where u.username = :username and u.failedLoginCount >= :max")
                .setParameter("until", lockUntil)
                .setParameter("username", username)
                .setParameter("max", maxFailures)
                .executeUpdate();
    }

    /** Clears the failure count and any expired lock after a successful sign-in; writes only when needed. */
    @Transactional
    public void recordSuccess(String username) {
        entityManager.createQuery("update User u set u.failedLoginCount = 0, u.lockedUntil = null "
                        + "where u.username = :username and (u.failedLoginCount <> 0 or u.lockedUntil is not null)")
                .setParameter("username", username)
                .executeUpdate();
    }
}
