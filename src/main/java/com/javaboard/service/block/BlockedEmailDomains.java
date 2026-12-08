package com.javaboard.service.block;

import com.javaboard.domain.security.AccessBlock;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.security.AccessBlockRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Whether an email uses a domain administrators blocked ({@code access_blocks}, type EMAIL_DOMAIN): a block covers
 * the domain and its subdomains ({@code test.com} also {@code mail.test.com}; {@code xyz} every {@code .xyz}). Read at
 * most every {@code javaboard.email-domain-block.cache-ttl} and again right after a change; an expired block no longer
 * applies, and nothing is refused when the blocks cannot be read. Members' own entries only: sign-up, SNS sign-up and
 * their own page (not administrators' member management).
 */
@Service
public class BlockedEmailDomains {

    public static final String BLOCKED = "이 이메일 도메인은 사용할 수 없습니다.";

    /** Blocked domain → end of the block ({@link Optional#empty()}: no end). */
    private final CachedBlocks<Map<String, Optional<Instant>>> rules;

    public BlockedEmailDomains(AccessBlockRepository blocks,
                               @Value("${javaboard.email-domain-block.cache-ttl:30s}") Duration cacheTtl) {
        this.rules = new CachedBlocks<>(blocks, AccessBlock.TYPE_EMAIL_DOMAIN, cacheTtl, list -> {
            var map = new HashMap<String, Optional<Instant>>();
            list.forEach(block -> map.put(block.getBlockValue(), Optional.ofNullable(block.getExpiresAt())));
            return Map.copyOf(map);
        }, Map.of());
    }

    public boolean isBlocked(String email) {
        var domain = EmailDomain.ofEmail(email);
        if (domain.isEmpty()) {
            return false;
        }
        var now = Instant.now();
        var current = rules.get(now);
        for (var name : domain.get().withParents()) {
            var end = current.get(name);
            if (end != null && end.map(now::isBefore).orElse(true)) {
                return true;
            }
        }
        return false;
    }

    /** Refuses (400 on field {@code email}) an email of a blocked domain. */
    public void requireAllowed(String email) {
        if (isBlocked(email)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "email", BLOCKED);
        }
    }

    @TransactionalEventListener
    public void onChanged(AccessBlocksChangedEvent event) {
        rules.clear();
    }
}
