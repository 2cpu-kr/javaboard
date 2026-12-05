package com.javaboard.service.block;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How many requests each User-Agent rule blocked, and when last, since this server started (memory only, per server):
 * shown next to the rules so administrators see which ones still catch anything.
 */
@Component
public class BlockedAgentCounts {

    /** One rule's blocked requests and the last time. */
    public record Count(long requests, Instant last) {
    }

    private final Instant since = Instant.now();
    private final ConcurrentHashMap<String, Count> counts = new ConcurrentHashMap<>();

    public void record(String rule) {
        var now = Instant.now();
        counts.merge(rule, new Count(1, now), (old, one) -> new Count(old.requests() + 1, now));
    }

    public Map<String, Count> snapshot() {
        return Map.copyOf(counts);
    }

    /** When counting started (this server's start). */
    public Instant since() {
        return since;
    }
}
