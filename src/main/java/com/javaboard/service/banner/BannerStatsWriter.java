package com.javaboard.service.banner;

import com.javaboard.domain.banner.BannerDailyStat;
import com.javaboard.repository.banner.BannerDailyStatRepository;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;

/**
 * Adds counts to a banner's day in {@code banner_daily_stats} without database-specific upserts: update the row, or
 * insert it when there is none; when the insert loses a race (another server inserted the row) the update is tried
 * again. Each step is its own transaction, since a failed insert aborts a PostgreSQL transaction.
 */
@Component
class BannerStatsWriter {

    private final BannerDailyStatRepository stats;
    private final EntityManager entityManager;
    private final TransactionTemplate transaction;

    BannerStatsWriter(BannerDailyStatRepository stats, EntityManager entityManager, PlatformTransactionManager transactions) {
        this.stats = stats;
        this.entityManager = entityManager;
        this.transaction = new TransactionTemplate(transactions);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** False when the counts could not be kept because the banner no longer exists. */
    boolean add(Long bannerId, LocalDate day, long impressions, long clicks) {
        if (update(bannerId, day, impressions, clicks)) {
            return true;
        }
        try {
            transaction.executeWithoutResult(status -> {
                entityManager.persist(new BannerDailyStat(bannerId, day, impressions, clicks));
                entityManager.flush();
            });
            return true;
        } catch (DataIntegrityViolationException rowAppearedOrBannerGone) {
            return update(bannerId, day, impressions, clicks);
        }
    }

    private boolean update(Long bannerId, LocalDate day, long impressions, long clicks) {
        Integer updated = transaction.execute(status -> stats.addCounts(bannerId, day, impressions, clicks));
        return updated != null && updated > 0;
    }
}
