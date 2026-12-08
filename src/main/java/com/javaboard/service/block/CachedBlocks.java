package com.javaboard.service.block;

import com.javaboard.domain.security.AccessBlock;
import com.javaboard.repository.security.AccessBlockRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;

/**
 * The rules built from the blocks of one {@code block_type}, read at most every {@code ttl} and again after
 * {@link #clear()} (call it on {@link AccessBlocksChangedEvent}). When the blocks cannot be read, the last rules stay,
 * or {@code empty} before the first read, so a database problem never blocks everybody.
 */
public final class CachedBlocks<T> {

    private static final Logger log = LoggerFactory.getLogger(CachedBlocks.class);

    private record Cached<T>(Instant readAt, T rules) {
    }

    private final AccessBlockRepository blocks;
    private final String type;
    private final Duration ttl;
    private final Function<List<AccessBlock>, T> build;
    private final T empty;
    private volatile Cached<T> cached = new Cached<>(Instant.EPOCH, null);

    public CachedBlocks(AccessBlockRepository blocks, String type, Duration ttl, Function<List<AccessBlock>, T> build, T empty) {
        this.blocks = blocks;
        this.type = type;
        this.ttl = ttl;
        this.build = build;
        this.empty = empty;
    }

    public T get(Instant now) {
        var current = cached;
        if (current.rules() != null && current.readAt().plus(ttl).isAfter(now)) {
            return current.rules();
        }
        try {
            var rules = build.apply(blocks.findByBlockTypeOrderByIdDesc(type));
            cached = new Cached<>(now, rules);
            return rules;
        } catch (RuntimeException e) {
            log.warn("Could not read the {} blocks: {}", type, e.toString());
            return current.rules() != null ? current.rules() : empty;
        }
    }

    public void clear() {
        cached = new Cached<>(Instant.EPOCH, null);
    }
}
