package com.javaboard.service.member;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Locks an account for a while after too many failed sign-ins within a time window, using
 * {@code users.failed_login_count}, {@code login_failed_since} (start of the window) and {@code locked_until}. Kept
 * in the database, so a lock holds across restarts and server instances and counts failures from every address.
 * Direct updates, so {@code updated_at} is not touched: a failed sign-in is not a change to the account.
 * Unknown usernames have no row and are left to the per-address limits.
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
        return lockedUntil(username, now).isPresent();
    }

    /** When the account's lock ends, while it is locked at {@code now}. */
    @Transactional(readOnly = true)
    public Optional<Instant> lockedUntil(String username, Instant now) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return entityManager.createQuery(
                        "select u.lockedUntil from User u where u.username = :username and u.lockedUntil > :now", Instant.class)
                .setParameter("username", username)
                .setParameter("now", now)
                .getResultStream().findFirst();
    }

    /**
     * Counts a failed sign-in at {@code now}. Failures counted before {@code windowStart} are forgotten (the window
     * starts again with this one). On reaching {@code maxFailures} the account is locked until {@code lockUntil} and
     * the count starts again.
     *
     * @return whether this failure locked the account
     */
    @Transactional
    public boolean recordFailure(String username, int maxFailures, Instant windowStart, Instant now, Instant lockUntil) {
        if (username == null || username.isBlank()) {
            return false;
        }
        // A new window when none is open or the open one has passed; otherwise one more in the open window.
        int counted = entityManager.createQuery("update User u set u.failedLoginCount = 1, u.loginFailedSince = :now "
                        + "where u.username = :username and (u.loginFailedSince is null or u.loginFailedSince <= :windowStart)")
                .setParameter("now", now)
                .setParameter("username", username)
                .setParameter("windowStart", windowStart)
                .executeUpdate();
        if (counted == 0) {
            counted = entityManager.createQuery(
                            "update User u set u.failedLoginCount = u.failedLoginCount + 1 where u.username = :username")
                    .setParameter("username", username)
                    .executeUpdate();
        }
        if (counted == 0) {
            return false;
        }
        return entityManager.createQuery("update User u set u.lockedUntil = :until, u.failedLoginCount = 0, "
                        + "u.loginFailedSince = null where u.username = :username and u.failedLoginCount >= :max")
                .setParameter("until", lockUntil)
                .setParameter("username", username)
                .setParameter("max", maxFailures)
                .executeUpdate() > 0;
    }

    /** Clears the failure count and any expired lock after a successful sign-in; writes only when needed. */
    @Transactional
    public void recordSuccess(String username) {
        entityManager.createQuery("update User u set u.failedLoginCount = 0, u.loginFailedSince = null, u.lockedUntil = null "
                        + "where u.username = :username and (u.failedLoginCount <> 0 or u.loginFailedSince is not null "
                        + "or u.lockedUntil is not null)")
                .setParameter("username", username)
                .executeUpdate();
    }
}
