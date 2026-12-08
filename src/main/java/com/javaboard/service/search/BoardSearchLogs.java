package com.javaboard.service.search;

import com.javaboard.config.StorageTimeZone;
import com.javaboard.domain.search.DailySearchStat;
import com.javaboard.domain.search.SearchLog;
import com.javaboard.dto.board.ArticleSearch;
import com.javaboard.dto.search.SiteSearch;
import com.javaboard.repository.common.UpdateOrInsert;
import com.javaboard.repository.search.DailySearchStatRepository;
import com.javaboard.repository.search.SearchLogRepository;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.settings.CachedSetting;
import com.javaboard.service.settings.SiteSettingChangedEvent;
import com.javaboard.service.settings.SiteSettingDefinition;
import com.javaboard.service.settings.SiteSettingDefinitions;
import com.javaboard.service.visitor.SeenToday;
import com.javaboard.service.visitor.VisitorIdentity;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Records board searches for the search statistics: every search (first page only, robots never) as a
 * {@code search_logs} row kept {@value #RETENTION_KEY} days, and the keyword once per person, day and board in
 * {@code daily_search_stats} (author searches only in the log). Nothing identifies the person; a person is told
 * apart only in this server's memory for the day ({@link VisitorIdentity}). A failure never breaks the board page.
 */
@Service
public class BoardSearchLogs implements SiteSettingDefinitions {

    public static final String RETENTION_KEY = "search.log_retention_days";
    /** The board id and field kept for a site search ({@code /search}); no board has id 0. */
    public static final long SITE_BOARD_ID = 0L;
    public static final String SITE_FIELD = "SITE";
    static final int DEFAULT_RETENTION_DAYS = 90;
    static final int MIN_RETENTION_DAYS = 1;
    static final int MAX_RETENTION_DAYS = 3650;
    private static final int MAX_REMEMBERED = 200_000;
    private static final Logger log = LoggerFactory.getLogger(BoardSearchLogs.class);

    private final SearchLogRepository logs;
    private final DailySearchStatRepository stats;
    private final UpdateOrInsert updateOrInsert;
    private final StorageTimeZone storageTimeZone;
    private final TransactionTemplate transaction;
    private final CachedSetting<Integer> retentionDays;
    private final SeenToday counted = new SeenToday(MAX_REMEMBERED);

    public BoardSearchLogs(SearchLogRepository logs, DailySearchStatRepository stats, UpdateOrInsert updateOrInsert,
                           StorageTimeZone storageTimeZone, PlatformTransactionManager transactions,
                           SiteSettingRepository settings,
                           @Value("${javaboard.search.settings-cache-ttl:60s}") Duration settingsCacheTtl) {
        this.logs = logs;
        this.stats = stats;
        this.updateOrInsert = updateOrInsert;
        this.storageTimeZone = storageTimeZone;
        this.transaction = new TransactionTemplate(transactions);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.retentionDays = new CachedSetting<>(settings, RETENTION_KEY, value -> Optional.of(SiteSettingDefinition
                .clampedNumber(value, MIN_RETENTION_DAYS, MAX_RETENTION_DAYS, DEFAULT_RETENTION_DAYS)),
                DEFAULT_RETENTION_DAYS, settingsCacheTtl);
    }

    @Override
    public String settingGroup() {
        return "방문자·검색";
    }

    @Override
    public List<SiteSettingDefinition> siteSettings() {
        return List.of(SiteSettingDefinition.number(RETENTION_KEY, DEFAULT_RETENTION_DAYS, MIN_RETENTION_DAYS,
                MAX_RETENTION_DAYS, "게시판 검색 기록(search_logs)을 보관할 날짜 수 (1~3650, 날짜별 검색어 집계는 계속 보관)",
                "검색 기록 보관 기간은 1~3650일 사이의 정수로 입력하세요."));
    }

    public int retentionDays() {
        return retentionDays.get();
    }

    /**
     * Records a search shown on page {@code page} of a board list with the {@code results} it found; nothing for page
     * 2 onwards or no search.
     */
    public void record(Long boardId, ArticleSearch search, int page, long results, HttpServletRequest request,
                       Authentication authentication) {
        if (!search.active() || page > 1) {
            return;
        }
        save(boardId, search.field().name(), search.query(), search.field() != ArticleSearch.Field.AUTHOR, results, request,
                authentication);
    }

    /**
     * Records a site search once: its first page in the default order over all boards (not the board tabs, other
     * pages or orders of the same search), as board {@value #SITE_BOARD_ID}.
     */
    public void recordSite(SiteSearch search, int page, long results, HttpServletRequest request,
                           Authentication authentication) {
        if (!search.active() || page > 1 || search.board() != null || search.sort() != SiteSearch.Sort.RELEVANCE) {
            return;
        }
        save(SITE_BOARD_ID, SITE_FIELD, search.query(), true, results, request, authentication);
    }

    private void save(Long boardId, String field, String query, boolean countKeyword, long results,
                      HttpServletRequest request, Authentication authentication) {
        VisitorIdentity.of(request, authentication).ifPresent(visitor -> {
            try {
                transaction.executeWithoutResult(status -> logs.save(new SearchLog(boardId, field, query, visitor.member(), results)));
                if (countKeyword) {
                    count(boardId, SearchKeywords.statKey(query), visitor);
                }
            } catch (RuntimeException e) {
                log.warn("Could not record a board search: {}", e.toString());
            }
        });
    }

    private void count(Long boardId, String keyword, VisitorIdentity visitor) {
        var today = LocalDate.now(storageTimeZone.zone());
        var seen = visitor.key() + "|" + boardId + "|" + keyword;
        if (counted.contains(today, seen)) {
            return;
        }
        updateOrInsert.apply(() -> stats.addOne(today, boardId, keyword), () -> new DailySearchStat(today, boardId, keyword, 1));
        counted.remember(today, seen);
    }

    /** Deletes search rows older than the retention period (the daily keyword counts stay). */
    @Scheduled(fixedDelayString = "${javaboard.search.cleanup-interval:6h}")
    public void removeOldLogs() {
        try {
            var before = Instant.now().minus(Duration.ofDays(retentionDays()));
            transaction.executeWithoutResult(status -> logs.deleteBefore(before));
        } catch (RuntimeException e) {
            log.warn("Could not remove old search logs: {}", e.toString());
        }
    }

    @TransactionalEventListener
    public void onSaved(SiteSettingChangedEvent event) {
        if (RETENTION_KEY.equals(event.key())) {
            retentionDays.evict();
        }
    }
}
