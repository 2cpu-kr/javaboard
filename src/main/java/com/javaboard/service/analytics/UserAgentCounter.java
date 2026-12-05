package com.javaboard.service.analytics;

import com.javaboard.config.StorageTimeZone;
import com.javaboard.domain.analytics.UserAgentDailyStat;
import com.javaboard.domain.common.Sha256;
import com.javaboard.repository.analytics.UserAgentDailyStatRepository;
import com.javaboard.repository.common.UpdateOrInsert;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.settings.CachedSetting;
import com.javaboard.service.settings.SiteSettingChangedEvent;
import com.javaboard.service.settings.SiteSettingDefinition;
import com.javaboard.service.settings.SiteSettingDefinitions;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts site requests per User-Agent and day (storage time zone) in memory, blocked ones too, and adds them to
 * {@code user_agent_daily_stats} every {@code javaboard.agent-stats.flush-interval} and when the server stops, so a
 * request costs no database write. A User-Agent is kept as its first {@value #MAX_LENGTH} characters (control
 * characters replaced, "" when none) and its SHA-256. Past {@value #MAX_PENDING} different User-Agents between two
 * writes the rest are counted together as {@value #OTHERS} (so a flood of random User-Agents cannot fill memory).
 * Rows older than site setting {@value #RETENTION_KEY} days are deleted.
 */
@Component
public class UserAgentCounter implements SiteSettingDefinitions {

    public static final String RETENTION_KEY = "agent_stats.retention_days";
    public static final String OTHERS = "(그 밖의 User-Agent)";
    static final int MAX_LENGTH = 300;
    static final int MAX_PENDING = 10_000;
    static final int DEFAULT_RETENTION_DAYS = 400;
    static final int MIN_RETENTION_DAYS = 31;
    static final int MAX_RETENTION_DAYS = 3650;
    private static final Logger log = LoggerFactory.getLogger(UserAgentCounter.class);

    private record Key(LocalDate day, String userAgent) {
    }

    private record Counts(long requests, long blocked) {
        Counts plus(Counts other) {
            return new Counts(requests + other.requests, blocked + other.blocked);
        }
    }

    private final ConcurrentHashMap<Key, Counts> pending = new ConcurrentHashMap<>();
    private final UserAgentDailyStatRepository stats;
    private final UpdateOrInsert updateOrInsert;
    private final StorageTimeZone storageTimeZone;
    private final TransactionTemplate transaction;
    private final CachedSetting<Integer> retentionDays;
    private final boolean scheduled;

    public UserAgentCounter(UserAgentDailyStatRepository stats, UpdateOrInsert updateOrInsert,
                            StorageTimeZone storageTimeZone, PlatformTransactionManager transactions,
                            SiteSettingRepository settings,
                            @Value("${javaboard.agent-stats.settings-cache-ttl:60s}") Duration settingsCacheTtl,
                            @Value("${javaboard.agent-stats.scheduled-flush:true}") boolean scheduled) {
        this.stats = stats;
        this.updateOrInsert = updateOrInsert;
        this.storageTimeZone = storageTimeZone;
        this.transaction = new TransactionTemplate(transactions);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.retentionDays = new CachedSetting<>(settings, RETENTION_KEY, value -> Optional.of(SiteSettingDefinition
                .clampedNumber(value, MIN_RETENTION_DAYS, MAX_RETENTION_DAYS, DEFAULT_RETENTION_DAYS)),
                DEFAULT_RETENTION_DAYS, settingsCacheTtl);
        this.scheduled = scheduled;
    }

    @Override
    public List<SiteSettingDefinition> siteSettings() {
        return List.of(SiteSettingDefinition.number(RETENTION_KEY, DEFAULT_RETENTION_DAYS, MIN_RETENTION_DAYS,
                MAX_RETENTION_DAYS, "User-Agent 통계(user_agent_daily_stats)를 보관할 날짜 수 (31~3650)",
                "User-Agent 통계 보관 기간은 31~3650일 사이의 정수로 입력하세요."));
    }

    /** Counts one request of {@code userAgent} ({@code null} when it sent none). */
    public void count(String userAgent, boolean blocked) {
        var key = new Key(LocalDate.now(storageTimeZone.zone()), stored(userAgent));
        if (pending.size() >= MAX_PENDING && !pending.containsKey(key)) {
            key = new Key(key.day(), OTHERS);
        }
        pending.merge(key, new Counts(1, blocked ? 1 : 0), Counts::plus);
    }

    /** The User-Agent as it is stored: control characters as "?", at most {@value #MAX_LENGTH} characters. */
    static String stored(String userAgent) {
        if (userAgent == null) {
            return "";
        }
        var builder = new StringBuilder(Math.min(userAgent.length(), MAX_LENGTH));
        userAgent.strip().codePoints().limit(MAX_LENGTH)
                .forEach(c -> builder.appendCodePoint(Character.isISOControl(c) ? '?' : c));
        return builder.toString();
    }

    @Scheduled(fixedDelayString = "${javaboard.agent-stats.flush-interval:60s}",
            initialDelayString = "${javaboard.agent-stats.flush-interval:60s}")
    public void tick() {
        if (scheduled) {
            flush();
        }
    }

    /** Writes every count kept so far; a failed write keeps the rest for the next time. */
    @PreDestroy
    public synchronized void flush() {
        for (var key : pending.keySet()) {
            var counts = pending.remove(key);
            if (counts == null) {
                continue;
            }
            try {
                var hash = Sha256.hex(key.userAgent());
                updateOrInsert.apply(() -> stats.addCounts(key.day(), hash, counts.requests(), counts.blocked()),
                        () -> new UserAgentDailyStat(key.day(), hash, key.userAgent(), counts.requests(), counts.blocked()));
            } catch (RuntimeException e) {
                pending.merge(key, counts, Counts::plus);
                log.warn("Could not write User-Agent statistics, kept for the next time: {}", e.toString());
                return;
            }
        }
    }

    /** Deletes the days older than the retention period. */
    @Scheduled(fixedDelayString = "${javaboard.agent-stats.cleanup-interval:6h}")
    public void removeOldDays() {
        try {
            var before = LocalDate.now(storageTimeZone.zone()).minusDays(retentionDays.get());
            transaction.executeWithoutResult(status -> stats.deleteBefore(before));
        } catch (RuntimeException e) {
            log.warn("Could not remove old User-Agent statistics: {}", e.toString());
        }
    }

    @TransactionalEventListener
    public void onSaved(SiteSettingChangedEvent event) {
        if (RETENTION_KEY.equals(event.key())) {
            retentionDays.evict();
        }
    }
}
