package com.javaboard.security;

import org.springframework.security.authentication.LockedException;

import java.time.Duration;

/**
 * A sign-in refused because of too many failures ({@link LoginAttemptLimiter}), with how long the refusal lasts, so
 * the login page can say when to try again ({@link LockPeriod}).
 */
public class SignInLockedException extends LockedException {

    private final transient Duration remaining;

    public SignInLockedException(Duration remaining) {
        super("Too many failed sign-in attempts");
        this.remaining = remaining;
    }

    /** Whole minutes left, rounded up (at least 1). */
    public long minutesLeft() {
        return LockPeriod.minutes(remaining);
    }
}
