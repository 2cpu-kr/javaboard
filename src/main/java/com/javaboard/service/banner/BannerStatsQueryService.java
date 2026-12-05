package com.javaboard.service.banner;

import com.javaboard.config.StorageTimeZone;
import com.javaboard.domain.banner.Banner;
import com.javaboard.domain.banner.BannerDailyStat;
import com.javaboard.dto.banner.BannerStatsRow;
import com.javaboard.dto.banner.BannerStatsView;
import com.javaboard.repository.banner.BannerDailyStatRepository;
import com.javaboard.repository.banner.BannerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Daily banner statistics for the admin menu {@value #MENU}: impressions, clicks and click-through rate per banner in a
 * period (at most {@value #MAX_DAYS} days, default the last {@value #DEFAULT_DAYS}), and one banner's days. Days are
 * dates of the storage time zone; counts still in memory ({@link BannerCounter}) are not included yet.
 */
@Service
public class BannerStatsQueryService {

    public static final String MENU = "banner-stats";
    static final int DEFAULT_DAYS = 30;
    static final int MAX_DAYS = 366;

    private final BannerDailyStatRepository stats;
    private final BannerRepository banners;
    private final StorageTimeZone storageTimeZone;

    public BannerStatsQueryService(BannerDailyStatRepository stats, BannerRepository banners,
                                   StorageTimeZone storageTimeZone) {
        this.stats = stats;
        this.banners = banners;
        this.storageTimeZone = storageTimeZone;
    }

    /** {@code from}/{@code to} may be missing (last 30 days) or swapped; a longer period is cut to its last 366 days. */
    @Transactional(readOnly = true)
    public BannerStatsView stats(LocalDate from, LocalDate to, Long bannerId) {
        var end = to != null ? to : LocalDate.now(storageTimeZone.zone());
        var start = from != null ? from : end.minusDays(DEFAULT_DAYS - 1);
        if (start.isAfter(end)) {
            var swap = start;
            start = end;
            end = swap;
        }
        if (ChronoUnit.DAYS.between(start, end) >= MAX_DAYS) {
            start = end.minusDays(MAX_DAYS - 1);
        }
        Map<Long, long[]> totals = new HashMap<>();
        for (var row : stats.totals(start, end)) {
            totals.put((Long) row[0], new long[]{((Number) row[1]).longValue(), ((Number) row[2]).longValue()});
        }
        var all = banners.findAllInOrder();
        var rows = all.stream().map(banner -> {
            var counts = totals.getOrDefault(banner.getId(), new long[2]);
            return row(banner.getId(), banner.getName(), banner.getGroup().getName(), banner.getType().label(),
                    counts[0], counts[1]);
        }).toList();
        var total = row(null, "합계", null, null, rows.stream().mapToLong(BannerStatsRow::impressions).sum(),
                rows.stream().mapToLong(BannerStatsRow::clicks).sum());
        var selected = bannerId == null ? null
                : all.stream().filter(banner -> banner.getId().equals(bannerId)).findFirst().orElse(null);
        var daily = selected == null ? List.<BannerStatsRow>of() : daily(selected, start, end);
        long max = daily.stream().mapToLong(BannerStatsRow::impressions).max().orElse(0);
        return new BannerStatsView(start, end, rows, total, selected == null ? null : selected.getId(),
                selected == null ? null : selected.getName(), daily, max);
    }

    /** Every day of the period, newest first, days without counts as zeros. */
    private List<BannerStatsRow> daily(Banner banner, LocalDate start, LocalDate end) {
        var byDay = stats.daily(banner.getId(), start, end).stream()
                .collect(Collectors.toMap(BannerDailyStat::getStatDate, Function.identity()));
        var days = new ArrayList<BannerStatsRow>();
        for (var day = end; !day.isBefore(start); day = day.minusDays(1)) {
            var stat = byDay.get(day);
            days.add(row(banner.getId(), day.toString(), null, null, stat == null ? 0 : stat.getImpressions(),
                    stat == null ? 0 : stat.getClicks()));
        }
        return days;
    }

    private static BannerStatsRow row(Long id, String label, String group, String type, long impressions, long clicks) {
        return new BannerStatsRow(id, label, group, type, impressions, clicks, rate(impressions, clicks));
    }

    /** Clicks per 100 impressions with two decimals ("0.00" without impressions). */
    static String rate(long impressions, long clicks) {
        if (impressions == 0) {
            return "0.00";
        }
        return BigDecimal.valueOf(clicks * 100L).divide(BigDecimal.valueOf(impressions), 2, RoundingMode.HALF_UP)
                .toPlainString();
    }
}
