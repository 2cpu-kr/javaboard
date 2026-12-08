package com.javaboard.service.block;

import com.javaboard.domain.security.AccessBlock;
import com.javaboard.repository.security.AccessBlockRepository;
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

    private record Rule(IpRange range, Instant expiresAt) {
        boolean blocks(int address, Instant now) {
            return (expiresAt == null || expiresAt.isAfter(now)) && range.contains(address);
        }
    }

    private final CachedBlocks<List<Rule>> rules;

    public BlockedAddresses(AccessBlockRepository blocks, @Value("${javaboard.ip-block.cache-ttl:30s}") Duration cacheTtl) {
        this.rules = new CachedBlocks<>(blocks, AccessBlock.TYPE_IP, cacheTtl, list -> list.stream()
                .flatMap(block -> IpRange.parse(block.getBlockValue()).map(range -> new Rule(range, block.getExpiresAt())).stream())
                .toList(), List.of());
    }

    public boolean isBlocked(String clientAddress) {
        var address = IpRange.address(clientAddress);
        if (address.isEmpty()) {
            return false;
        }
        var now = Instant.now();
        return rules.get(now).stream().anyMatch(rule -> rule.blocks(address.get(), now));
    }

    @TransactionalEventListener
    public void onChanged(AccessBlocksChangedEvent event) {
        rules.clear();
    }
}
