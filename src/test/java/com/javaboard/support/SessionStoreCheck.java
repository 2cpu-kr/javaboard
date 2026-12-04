package com.javaboard.support;

import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs Spring Session JDBC against whatever {@code SPRING_SESSION} tables the context has, so the migration tests
 * prove that the tables made by the V1 migration work with the session store (not only that they exist).
 */
public final class SessionStoreCheck {

    private SessionStoreCheck() {
    }

    public static void saveFindExpireAndDelete(JdbcIndexedSessionRepository sessions) {
        check(sessions, sessions::cleanUpExpiredSessions);
    }

    // Generic so the sessions are used through the public Session interface (JdbcSession is not public).
    private static <S extends Session> void check(FindByIndexNameSessionRepository<S> sessions, Runnable cleanUpExpired) {
        var principal = "session-check-" + System.nanoTime();
        var session = sessions.createSession();
        session.setAttribute(FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME, principal);
        session.setAttribute("javaboard.check", "x".repeat(4000));
        sessions.save(session);

        var found = sessions.findById(session.getId());
        assertThat(found).isNotNull();
        assertThat(found.<String>getAttribute("javaboard.check")).hasSize(4000);
        assertThat(sessions.findByPrincipalName(principal)).containsOnlyKeys(session.getId());

        // Changing an attribute updates the stored row.
        found.setAttribute("javaboard.check", "changed");
        sessions.save(found);
        assertThat(sessions.findById(session.getId()).<String>getAttribute("javaboard.check")).isEqualTo("changed");

        // Idle past its limit: no longer found, and the clean-up job removes it.
        var idle = sessions.findById(session.getId());
        idle.setMaxInactiveInterval(Duration.ofSeconds(1));
        idle.setLastAccessedTime(Instant.now().minusSeconds(60));
        sessions.save(idle);
        assertThat(sessions.findById(session.getId())).isNull();
        cleanUpExpired.run();
        assertThat(sessions.findByPrincipalName(principal)).isEmpty();

        var deleted = sessions.createSession();
        sessions.save(deleted);
        sessions.deleteById(deleted.getId());
        assertThat(sessions.findById(deleted.getId())).isNull();
    }
}
