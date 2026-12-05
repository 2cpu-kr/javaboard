package com.javaboard.security;

import java.time.Duration;

/**
 * The message for a sign-in refused after too many failures ({@link LoginAttemptLimiter}), with the time left. The
 * login pages read the minutes from {@code ?error=locked&minutes=N}: only a whole number up to
 * {@link LoginLimits#MAX_LOCK} is used, so the address cannot put other text on the page.
 */
public final class LockPeriod {

    static final String GENERAL = "로그인 오류가 과도하게 발생하여 로그인이 잠시 차단되었습니다. 잠시 후 다시 시도하세요.";

    private LockPeriod() {
    }

    /** Whole minutes left, rounded up (at least 1). */
    public static long minutes(Duration remaining) {
        return Math.max(1, (remaining.toSeconds() + 59) / 60);
    }

    public static String message(Duration remaining) {
        return message(minutes(remaining));
    }

    /** The message for the {@code minutes} request parameter of the login pages. */
    public static String message(String minutes) {
        try {
            return message(Long.parseLong(minutes == null ? "" : minutes.strip()));
        } catch (NumberFormatException e) {
            return GENERAL;
        }
    }

    private static String message(long minutes) {
        if (minutes < 1 || minutes > LoginLimits.MAX_LOCK.toMinutes()) {
            return GENERAL;
        }
        return "로그인 오류가 과도하게 발생하여 " + describe(minutes) + " 동안 로그인이 차단되었습니다. 잠시 후 다시 시도하세요.";
    }

    /** "15분", "2시간", "1시간 30분". */
    static String describe(long minutes) {
        long hours = minutes / 60;
        long rest = minutes % 60;
        if (hours == 0) {
            return rest + "분";
        }
        return rest == 0 ? hours + "시간" : hours + "시간 " + rest + "분";
    }
}
