package com.javaboard.service.block;

import com.javaboard.domain.security.AccessBlock;
import com.javaboard.repository.security.AccessBlockRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Whether a client address is blocked by an administrator's IP rule ({@code access_blocks}, type IP). The rules are
 * read at most every {@code javaboard.ip-block.cache-ttl} and again right after a change; an expired rule no longer
 * blocks. When the rules cannot be read, nothing is blocked (the site keeps working).
 */
@Service
public class BlockedAddresses {

    private static final Logger log = LoggerFactory.getLogger(BlockedAddresses.class);

    private final AccessBlockRepository blocks;
    private final Duration cacheTtl;
    private volatile Cached cached = new Cached(Instant.EPOCH, null);

    private record Rule(IpRange range, Instant expiresAt) {
        boolean blocks(int address, Instant now) {
            return (expiresAt == null || expiresAt.isAfter(now)) && range.contains(address);
        }
    }

    private record Cached(Instant readAt, List<Rule> rules) {
    }

    public BlockedAddresses(AccessBlockRepository blocks, @Value("${javaboard.ip-block.cache-ttl:30s}") Duration cacheTtl) {
        this.blocks = blocks;
        this.cacheTtl = cacheTtl;
    }

    public boolean isBlocked(String clientAddress) {
        var address = IpRange.address(clientAddress);
        if (address.isEmpty()) {
            return false;
        }
        var now = Instant.now();
        return rules(now).stream().anyMatch(rule -> rule.blocks(address.get(), now));
    }

    private List<Rule> rules(Instant now) {
        var current = cached;
        if (current.rules() != null && current.readAt().plus(cacheTtl).isAfter(now)) {
            return current.rules();
        }
        try {
            var rules = blocks.findByBlockTypeOrderByIdDesc(AccessBlock.TYPE_IP).stream()
                    .flatMap(block -> IpRange.parse(block.getBlockValue()).map(range -> new Rule(range, block.getExpiresAt())).stream())
                    .toList();
            cached = new Cached(now, rules);
            return rules;
        } catch (RuntimeException e) {
            log.warn("Could not read the IP blocks: {}", e.toString());
            return current.rules() != null ? current.rules() : List.of();
        }
    }

    @TransactionalEventListener
    public void onChanged(AccessBlocksChangedEvent event) {
        cached = new Cached(Instant.EPOCH, null);
    }
}
