package com.javaboard.security;

import java.time.Duration;

/**
 * The sign-in failure limits in force, as administrators set them ({@link LoginLimitSettings}): failures are counted
 * within {@code window}; reaching a limit refuses sign-ins for {@code lock}, doubled each time the same key is locked
 * again within {@link #STRIKE_MEMORY}, never longer than {@link #MAX_LOCK}.
 *
 * @param perAccountAndIp failures one address may make on one username (the attacker is refused, the owner elsewhere
 *                        is not)
 * @param perIp           failures one address may make on any usernames (password spraying, credential stuffing)
 * @param perAccount      failures one account may receive from all addresses together (distributed guessing)
 */
public record LoginLimits(Duration window, Duration lock, int perAccountAndIp, int perIp, int perAccount) {

    /** How long a lock is remembered for doubling the next one. */
    public static final Duration STRIKE_MEMORY = Duration.ofHours(24);
    public static final Duration MAX_LOCK = Duration.ofHours(24);

    /** How long the {@code strike}-th lock within {@link #STRIKE_MEMORY} lasts (1 = the first). */
    public Duration lockFor(int strike) {
        var duration = lock;
        for (int i = 1; i < strike && duration.compareTo(MAX_LOCK) < 0; i++) {
            duration = duration.multipliedBy(2);
        }
        return duration.compareTo(MAX_LOCK) > 0 ? MAX_LOCK : duration;
    }
}
