package com.javaboard.service.banner;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * What a browser's User-Agent says about the visitor, for banners: phones and tablets see MOBILE banners (as
 * gnuboard decides), and search engines, link previews and other robots are not counted as impressions or clicks.
 */
final class VisitorAgent {

    private static final Pattern MOBILE = Pattern.compile("mobi|android|iphone|ipad|ipod|windows phone|blackberry|opera mini");
    private static final Pattern ROBOT = Pattern.compile(
            "bot|crawl|spider|slurp|preview|facebookexternalhit|embedly|curl|wget|python-requests|httpclient|headless");

    private VisitorAgent() {
    }

    static boolean isMobile(String userAgent) {
        return userAgent != null && MOBILE.matcher(userAgent.toLowerCase(Locale.ROOT)).find();
    }

    /** A robot, or no User-Agent at all (browsers always send one). */
    static boolean isRobot(String userAgent) {
        return userAgent == null || userAgent.isBlank() || ROBOT.matcher(userAgent.toLowerCase(Locale.ROOT)).find();
    }
}
