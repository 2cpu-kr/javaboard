package com.javaboard.dto.banner;

/** Impressions and clicks of one banner (or one day) with the click-through rate in percent ("0.00"). */
public record BannerStatsRow(Long bannerId, String label, String groupName, String typeLabel, long impressions,
                             long clicks, String clickRate) {
}
