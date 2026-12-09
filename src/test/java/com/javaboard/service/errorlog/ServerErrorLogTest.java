package com.javaboard.service.errorlog;

import com.javaboard.domain.errorlog.ServerError;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The server error records: once per request, a per-minute cap, browsers that went away are not errors. */
class ServerErrorLogTest {

    private final List<ServerError> saved = new ArrayList<>();
    private final ServerErrorWriter writer = new ServerErrorWriter(null) {
        @Override
        public void save(ServerError error) {
            saved.add(error);
        }
    };

    @Test
    void aRequestIsRecordedOnceAndPastTheCapOnlyTheApplicationLogGetsIt() {
        var log = new ServerErrorLog(writer, 2, Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC));
        var first = request();
        log.record(first, new IllegalStateException("one"), 500);
        log.record(first, new IllegalStateException("again"), 500);
        log.record(request(), new IllegalStateException("two"), 500);
        log.record(request(), new IllegalStateException("three"), 500);

        assertThat(saved).extracting(ServerError::getMessage).containsExactly("one", "two");
        assertThat(saved.getFirst().getPath()).isEqualTo("/boards/free");
    }

    @Test
    void aBrowserThatWentAwayIsNotAnError() {
        var log = new ServerErrorLog(writer, 10, Clock.systemUTC());
        log.record(request(), new IOException("Broken pipe"), 500);
        assertThat(saved).isEmpty();
    }

    private static MockHttpServletRequest request() {
        var request = new MockHttpServletRequest("GET", "/boards/free");
        request.setQueryString("q=secret");
        request.setRemoteAddr("192.0.2.1");
        return request;
    }
}
