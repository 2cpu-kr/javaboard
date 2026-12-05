package com.javaboard.domain.banner;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Impressions and clicks of one banner on one day of the storage time zone ({@code banner_daily_stats}). */
@Entity
@Table(name = "banner_daily_stats")
public class BannerDailyStat {

    @EmbeddedId
    private BannerDailyStatId id;

    @Column(nullable = false)
    private Long impressions = 0L;

    @Column(nullable = false)
    private Long clicks = 0L;

    protected BannerDailyStat() {
    }

    public BannerDailyStat(Long bannerId, LocalDate statDate, long impressions, long clicks) {
        this.id = new BannerDailyStatId(bannerId, statDate);
        this.impressions = impressions;
        this.clicks = clicks;
    }

    public Long getBannerId() { return id.getBannerId(); }
    public LocalDate getStatDate() { return id.getStatDate(); }
    public long getImpressions() { return impressions; }
    public long getClicks() { return clicks; }
}
