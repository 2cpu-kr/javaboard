package com.javaboard.domain.banner;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/** The key of {@link BannerDailyStat}: banner and day. */
@Embeddable
public class BannerDailyStatId implements Serializable {

    @Column(name = "banner_id", nullable = false)
    private Long bannerId;

    @Column(name = "stat_date", nullable = false)
    private LocalDate statDate;

    protected BannerDailyStatId() {
    }

    public BannerDailyStatId(Long bannerId, LocalDate statDate) {
        this.bannerId = bannerId;
        this.statDate = statDate;
    }

    public Long getBannerId() { return bannerId; }
    public LocalDate getStatDate() { return statDate; }

    @Override
    public boolean equals(Object other) {
        return other instanceof BannerDailyStatId that && Objects.equals(bannerId, that.bannerId)
                && Objects.equals(statDate, that.statDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bannerId, statDate);
    }
}
