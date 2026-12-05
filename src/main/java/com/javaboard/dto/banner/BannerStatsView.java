package com.javaboard.dto.banner;

import java.time.LocalDate;
import java.util.List;

/**
 * The banner statistics page: totals per banner in the period, and when one banner is chosen, its days
 * ({@code daily}, every day of the period, zeros included, newest first; {@code maxImpressions} scales the bars).
 */
public record BannerStatsView(LocalDate from, LocalDate to, List<BannerStatsRow> banners, BannerStatsRow total,
                              Long selectedId, String selectedName, List<BannerStatsRow> daily, long maxImpressions) {
}
