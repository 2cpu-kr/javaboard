package com.javaboard.dto.banner;

/**
 * A banner as a site page draws it ({@code fragments/banner}): an image (with {@code clickUrl} when it links
 * somewhere) or an AdSense unit.
 */
public record ShownBanner(Long id, boolean image, String imageUrl, String imageAlt, String clickUrl,
                          boolean newWindow, String adsenseClient, String adsenseSlot) {
}
