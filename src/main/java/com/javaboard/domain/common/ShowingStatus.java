package com.javaboard.domain.common;

import java.time.Instant;

/**
 * Where something shown for a period (banners, popups) stands, for admin lists: shown now (LIVE), not yet (SCHEDULED),
 * past its end (ENDED) or switched off (OFF). A missing start or end leaves that side open.
 */
public enum ShowingStatus {
    LIVE, SCHEDULED, ENDED, OFF;

    public static ShowingStatus of(boolean active, Instant startsAt, Instant endsAt, Instant now) {
        if (!active) {
            return OFF;
        }
        if (startsAt != null && now.isBefore(startsAt)) {
            return SCHEDULED;
        }
        return endsAt != null && !now.isBefore(endsAt) ? ENDED : LIVE;
    }
}
