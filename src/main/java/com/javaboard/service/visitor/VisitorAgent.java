package com.javaboard.service.visitor;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * What a browser's User-Agent says about the visitor: phones and tablets see MOBILE banners (as gnuboard decides), and
 * search engines, link previews and other robots are not counted (banner impressions and clicks, current visitors).
 */
public final class VisitorAgent {

    private static final Pattern MOBILE = Pattern.compile("mobi|android|iphone|ipad|ipod|windows phone|blackberry|opera mini");
    private static final Pattern ROBOT = Pattern.compile(
            "bot|crawl|spider|slurp|preview|facebookexternalhit|embedly|curl|wget|python-requests|httpclient|headless");

    private VisitorAgent() {
    }

    public static boolean isMobile(String userAgent) {
        return userAgent != null && MOBILE.matcher(userAgent.toLowerCase(Locale.ROOT)).find();
    }

    /** A robot, or no User-Agent at all (browsers always send one). */
    public static boolean isRobot(String userAgent) {
        return userAgent == null || userAgent.isBlank() || ROBOT.matcher(userAgent.toLowerCase(Locale.ROOT)).find();
    }

    /**
     * A User-Agent as it is stored (statistics, download history): trimmed, control characters as "?", at most
     * {@code maxLength} characters; {@code ""} when none.
     */
    public static String forStorage(String userAgent, int maxLength) {
        if (userAgent == null) {
            return "";
        }
        var builder = new StringBuilder(Math.min(userAgent.length(), maxLength));
        userAgent.strip().codePoints().limit(maxLength)
                .forEach(c -> builder.appendCodePoint(Character.isISOControl(c) ? '?' : c));
        return builder.toString();
    }
}
