package com.javaboard.service.analytics;

import com.javaboard.config.StorageTimeZone;
import com.javaboard.repository.analytics.DailyVisitStatRepository;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.settings.CachedSetting;
import com.javaboard.service.settings.SiteSettingChangedEvent;
import com.javaboard.service.settings.SiteSettingDefinition;
import com.javaboard.service.settings.SiteSettingDefinitions;
import com.javaboard.service.visitor.VisitorIdentity;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Daily visitors (gnuboard's 방문자 통계, roughly): each person counts once a day, on their first site page of the day
 * (a member by account, a guest by IP address and browser; robots never). Days are dates of the storage time zone.
 * This server remembers who it already counted today, so later page requests write nothing. Administrators may show
 * today's and this month's numbers in the site sidebar ({@value #SIDEBAR_KEY}).
 */
@Service
public class DailyVisitors implements SiteSettingDefinitions {

    public static final String SIDEBAR_KEY = "visit.show_in_sidebar";
    /** How long the per-visitor rows are kept (only to count each person once a day); the daily totals stay. */
    static final int LOG_RETENTION_DAYS = 31;
    /** Beyond this many visitors a day, this server stops remembering them and lets the database tell. */
    private static final int MAX_REMEMBERED = 200_000;
    private static final Logger log = LoggerFactory.getLogger(DailyVisitors.class);

    private final VisitRecorder recorder;
    private final DailyVisitStatRepository stats;
    private final StorageTimeZone storageTimeZone;
    private final CachedSetting<Boolean> showInSidebar;
    private final Duration countCache;
    private volatile Day remembered = new Day(LocalDate.MIN, ConcurrentHashMap.newKeySet());
    private volatile CachedCounts cachedCounts = new CachedCounts(Instant.EPOCH, null);

    private record CachedCounts(Instant readAt, SidebarCounts counts) {
    }

    private record Day(LocalDate date, Set<String> counted) {
    }

    /** Today's and this month's visitors, as the sidebar shows them. */
    public record SidebarCounts(long today, long month) {
    }

    public DailyVisitors(VisitRecorder recorder, DailyVisitStatRepository stats, StorageTimeZone storageTimeZone,
                         SiteSettingRepository settings,
                         @Value("${javaboard.visit.settings-cache-ttl:60s}") Duration settingsCacheTtl,
                         @Value("${javaboard.visit.count-cache:10s}") Duration countCache) {
        this.recorder = recorder;
        this.countCache = countCache;
        this.stats = stats;
        this.storageTimeZone = storageTimeZone;
        this.showInSidebar = new CachedSetting<>(settings, SIDEBAR_KEY, value -> Optional.of("true".equals(value)),
                false, settingsCacheTtl);
    }

    @Override
    public List<SiteSettingDefinition> siteSettings() {
        return List.of(SiteSettingDefinition.bool(SIDEBAR_KEY, false,
                "공개 화면 사이드바에 오늘·이번 달 방문자 수를 보여 줄지 (관리자 > 방문자 통계 화면에서 변경)"));
    }

    public LocalDate today() {
        return LocalDate.now(storageTimeZone.zone());
    }

    /** Counts the visitor of this site page request once a day. A database error never breaks the page. */
    public void visit(HttpServletRequest request, Authentication authentication) {
        VisitorIdentity.of(request, authentication).ifPresent(visitor -> {
            var day = currentDay();
            if (day.counted().contains(visitor.key())) {
                return;
            }
            try {
                recorder.record(day.date(), visitor);
                if (day.counted().size() < MAX_REMEMBERED) {
                    day.counted().add(visitor.key());
                }
            } catch (RuntimeException e) {
                log.warn("Could not count a daily visitor: {}", e.toString());
            }
        });
    }

    private Day currentDay() {
        var today = today();
        var day = remembered;
        if (!day.date().equals(today)) {
            day = new Day(today, ConcurrentHashMap.newKeySet());
            remembered = day;
        }
        return day;
    }

    public boolean shownInSidebar() {
        return showInSidebar.get();
    }

    /**
     * Today's and this month's visitors when administrators show them in the sidebar (read at most every
     * {@code javaboard.visit.count-cache}); empty otherwise.
     */
    @Transactional(readOnly = true)
    public Optional<SidebarCounts> sidebarCounts() {
        if (!shownInSidebar()) {
            return Optional.empty();
        }
        var now = Instant.now();
        var cached = cachedCounts;
        if (cached.counts() != null && cached.readAt().plus(countCache).isAfter(now)) {
            return Optional.of(cached.counts());
        }
        var today = today();
        var counts = new SidebarCounts(stats.sumBetween(today, today), stats.sumBetween(today.withDayOfMonth(1), today));
        cachedCounts = new CachedCounts(now, counts);
        return Optional.of(counts);
    }

    /** Drops the per-visitor rows older than {@value #LOG_RETENTION_DAYS} days (the daily totals stay). */
    @Scheduled(fixedDelayString = "${javaboard.visit.cleanup-interval:6h}")
    public void removeOldLogs() {
        try {
            recorder.removeLogsBefore(today().minusDays(LOG_RETENTION_DAYS));
        } catch (RuntimeException e) {
            log.warn("Could not remove old visit logs: {}", e.toString());
        }
    }

    @TransactionalEventListener
    public void onSaved(SiteSettingChangedEvent event) {
        if (SIDEBAR_KEY.equals(event.key())) {
            showInSidebar.evict();
        }
    }
}
