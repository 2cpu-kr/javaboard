package com.javaboard.dto.errorlog;

/**
 * The requests for addresses without a page from one client address in a month, for administrators.
 *
 * @param blocked whether an IP block covers the address now
 */
public record NotFoundView(String ipAddress, long hits, String lastPath, String userAgent, String firstSeen,
                           String lastSeen, boolean blocked) {
}
