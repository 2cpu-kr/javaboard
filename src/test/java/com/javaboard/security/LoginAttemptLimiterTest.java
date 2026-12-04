package com.javaboard.security;

import com.javaboard.service.member.AccountLockService;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoginAttemptLimiterTest {

    private final MutableClock clock = new MutableClock();
    private final AccountLockService accountLocks = mock(AccountLockService.class);
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(accountLocks, 3, 5, Duration.ofMinutes(15), clock);

    @Test
    void tooManyFailuresFromOneAddressLockEveryUsernameFromItUntilThePeriodEnds() {
        for (int i = 0; i < 4; i++) {
            limiter.recordFailure("user" + i, "203.0.113.7");
        }
        assertThat(limiter.isLocked("anyone", "203.0.113.7")).isFalse();
        limiter.recordFailure("user4", "203.0.113.7");
        assertThat(limiter.isLocked("anyone", "203.0.113.7")).isTrue();
        assertThat(limiter.isLocked("anyone", "203.0.113.8")).isFalse();

        clock.advance(Duration.ofMinutes(15));
        assertThat(limiter.isLocked("anyone", "203.0.113.7")).isFalse();
    }

    @Test
    void accountFailuresAreCountedInTheDatabaseWithTheLockEnd() {
        limiter.recordFailure("admin", "203.0.113.7");
        verify(accountLocks).recordFailure("admin", 3, Instant.parse("2026-12-04T00:15:00Z"));

        when(accountLocks.isLocked("admin", clock.instant())).thenReturn(true);
        assertThat(limiter.isLocked("admin", "198.51.100.1")).isTrue();

        limiter.recordSuccess("admin");
        verify(accountLocks).recordSuccess("admin");
    }

    @Test
    void aDatabaseErrorDoesNotTurnIntoAServerError() {
        when(accountLocks.isLocked(any(), any())).thenThrow(new IllegalStateException("database unavailable"));
        doThrow(new IllegalStateException("database unavailable")).when(accountLocks).recordFailure(any(), anyInt(), any());
        assertThat(limiter.isLocked("admin", "203.0.113.7")).isFalse();
        limiter.recordFailure("admin", "203.0.113.7");
    }

    @Test
    void theCounterStopsTrackingNewKeysWhenFullButKeepsExistingCounts() {
        var counter = new WindowedCounter(Duration.ofMinutes(1), 2, clock);
        assertThat(counter.increment("a")).isEqualTo(1);
        assertThat(counter.increment("b")).isEqualTo(1);
        assertThat(counter.increment("c")).isZero();
        assertThat(counter.increment("a")).isEqualTo(2);

        clock.advance(Duration.ofMinutes(1));
        assertThat(counter.increment("c")).isEqualTo(1);
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-04T00:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
