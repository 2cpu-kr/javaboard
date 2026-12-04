package com.javaboard.security;

import com.javaboard.repository.member.SessionAccount;
import com.javaboard.repository.member.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RecentAuthenticationCacheTest {

    private static final long USER_ID = 7L;
    private static final String HASH = "$2a$10$current";

    private final UserRepository userRepository = mock(UserRepository.class);
    private final MutableClock clock = new MutableClock();
    private final RecentAuthenticationCache cache = new RecentAuthenticationCache(userRepository, Duration.ofMinutes(5), clock);

    @Test
    void aRecentSignInIsAnsweredWhileTheAccountIsUnchanged() {
        when(userRepository.findActiveSessionAccount(USER_ID)).thenReturn(Optional.of(new SessionAccount(HASH, 3L)));
        cache.remember(attempt("S3cure!pass"), signedIn());

        var hit = cache.find(attempt("S3cure!pass"));
        assertThat(hit).isNotNull();
        assertThat(hit.isAuthenticated()).isTrue();
        assertThat(hit.getCredentials()).isNull();
        assertThat(((DatabaseUserPrincipal) hit.getPrincipal()).getUserId()).isEqualTo(USER_ID);
        assertThat(cache.find(attempt("Wrong!pass1"))).isNull();
    }

    @Test
    void aChangedPasswordABlockedAccountOrAnExpiredEntryIsNotTrusted() {
        cache.remember(attempt("S3cure!pass"), signedIn());
        when(userRepository.findActiveSessionAccount(USER_ID)).thenReturn(Optional.of(new SessionAccount("$2a$10$changed", 3L)));
        assertThat(cache.find(attempt("S3cure!pass"))).isNull();

        cache.remember(attempt("S3cure!pass"), signedIn());
        when(userRepository.findActiveSessionAccount(USER_ID)).thenReturn(Optional.empty());
        assertThat(cache.find(attempt("S3cure!pass"))).isNull();

        cache.remember(attempt("S3cure!pass"), signedIn());
        when(userRepository.findActiveSessionAccount(USER_ID)).thenReturn(Optional.of(new SessionAccount(HASH, 3L)));
        clock.advance(Duration.ofMinutes(5));
        assertThat(cache.find(attempt("S3cure!pass"))).isNull();
    }

    @Test
    void aZeroTtlTurnsTheCacheOff() {
        var off = new RecentAuthenticationCache(userRepository, Duration.ZERO, clock);
        off.remember(attempt("S3cure!pass"), signedIn());
        assertThat(off.find(attempt("S3cure!pass"))).isNull();
        verifyNoInteractions(userRepository);
    }

    private static UsernamePasswordAuthenticationToken attempt(String password) {
        return UsernamePasswordAuthenticationToken.unauthenticated("someone", password);
    }

    private static UsernamePasswordAuthenticationToken signedIn() {
        var principal = new DatabaseUserPrincipal(USER_ID, 3L, "someone", HASH, true, List.of());
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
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
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
