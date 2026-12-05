package com.javaboard.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Locks a key (an address, or an address with a username) for a while once it fails too often within the failure
 * window, in memory per server. Each lock is remembered for {@link LoginLimits#STRIKE_MEMORY} so that the next one
 * lasts twice as long ({@link LoginLimits#lockFor}). All maps are capped like {@link WindowedCounter}.
 */
final class FailureLock {

    private final WindowedCounter failures;
    private final WindowedCounter strikes;
    private final ConcurrentHashMap<String, Instant> locks = new ConcurrentHashMap<>();
    private final int maxKeys;
    private final Clock clock;

    FailureLock(Supplier<Duration> window, int maxKeys, Clock clock) {
        this.failures = new WindowedCounter(window, maxKeys, clock);
        this.strikes = new WindowedCounter(LoginLimits.STRIKE_MEMORY, maxKeys, clock);
        this.maxKeys = maxKeys;
        this.clock = clock;
    }

    /** When the key's lock ends, while it is locked. */
    Optional<Instant> lockedUntil(String key) {
        if (key == null) {
            return Optional.empty();
        }
        var until = locks.get(key);
        if (until == null) {
            return Optional.empty();
        }
        if (!clock.instant().isBefore(until)) {
            locks.remove(key, until);
            return Optional.empty();
        }
        return Optional.of(until);
    }

    /** Counts a failure; the {@code max}-th within the window locks the key, and its count starts again. */
    void recordFailure(String key, int max, LoginLimits limits) {
        if (key == null || failures.increment(key) < max) {
            return;
        }
        failures.reset(key);
        var now = clock.instant();
        var until = now.plus(limits.lockFor(Math.max(1, strikes.increment(key))));
        if (!locks.containsKey(key) && locks.size() >= maxKeys) {
            locks.values().removeIf(end -> !now.isBefore(end));
            if (locks.size() >= maxKeys) {
                return;
            }
        }
        locks.put(key, until);
    }

    /** Forgets the key's failures after a successful sign-in (a lock and its strikes stay). */
    void reset(String key) {
        failures.reset(key);
    }

    void clear() {
        failures.clear();
        strikes.clear();
        locks.clear();
    }
}
