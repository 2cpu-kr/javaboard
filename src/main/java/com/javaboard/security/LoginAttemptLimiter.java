package com.javaboard.security;

import com.javaboard.service.member.AccountLockService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/**
 * Stops password guessing for form login and HTTP Basic alike, with two limits:
 * <ul>
 *   <li>per account: after {@code max-failures-per-username} consecutive failed sign-ins the account is locked for
 *       {@code lock-duration} ({@code users.locked_until}, see {@link AccountLockService}); a successful sign-in
 *       clears the count;</li>
 *   <li>per client address: after {@code max-failures-per-ip} failed sign-ins within {@code lock-duration} the
 *       address is refused for the rest of that period, whatever username it tries (kept in memory per server).</li>
 * </ul>
 * While either limit applies, attempts are refused even with the right password.
 */
@Component
public class LoginAttemptLimiter {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptLimiter.class);
    private static final int MAX_TRACKED_ADDRESSES = 10_000;

    private final AccountLockService accountLocks;
    private final int maxFailuresPerUsername;
    private final int maxFailuresPerIp;
    private final Duration lockDuration;
    private final Clock clock;
    private final WindowedCounter byIp;

    @Autowired
    public LoginAttemptLimiter(AccountLockService accountLocks,
                               @Value("${javaboard.security.login.max-failures-per-username:5}") int maxFailuresPerUsername,
                               @Value("${javaboard.security.login.max-failures-per-ip:20}") int maxFailuresPerIp,
                               @Value("${javaboard.security.login.lock-duration:15m}") Duration lockDuration) {
        this(accountLocks, maxFailuresPerUsername, maxFailuresPerIp, lockDuration, Clock.systemUTC());
    }

    LoginAttemptLimiter(AccountLockService accountLocks, int maxFailuresPerUsername, int maxFailuresPerIp,
                        Duration lockDuration, Clock clock) {
        this.accountLocks = accountLocks;
        this.maxFailuresPerUsername = maxFailuresPerUsername;
        this.maxFailuresPerIp = maxFailuresPerIp;
        this.lockDuration = lockDuration;
        this.clock = clock;
        this.byIp = new WindowedCounter(lockDuration, MAX_TRACKED_ADDRESSES, clock);
    }

    /** Whether sign-in attempts for this username or from this address are refused for now. */
    public boolean isLocked(String username, String ipAddress) {
        if (byIp.count(ipAddress) >= maxFailuresPerIp) {
            return true;
        }
        try {
            return accountLocks.isLocked(username, clock.instant());
        } catch (RuntimeException e) {
            // The password check that follows needs the database too and fails on its own.
            log.warn("Could not read the account lock", e);
            return false;
        }
    }

    public void recordFailure(String username, String ipAddress) {
        byIp.increment(ipAddress);
        try {
            accountLocks.recordFailure(username, maxFailuresPerUsername, clock.instant().plus(lockDuration));
        } catch (RuntimeException e) {
            log.warn("Could not count the failed sign-in", e);
        }
    }

    public void recordSuccess(String username) {
        try {
            accountLocks.recordSuccess(username);
        } catch (RuntimeException e) {
            log.warn("Could not clear the failed sign-in count", e);
        }
    }

    /** Forgets the per-address counts, e.g. between tests. Account locks stay in the database. */
    public void clear() {
        byIp.clear();
    }
}
