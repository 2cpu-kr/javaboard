package com.javaboard.dto.point;

import org.springframework.data.domain.Page;

/** A member's own points page: balance, what expires within {@code soonDays} days, and history. */
public record MemberPoints(long balance, long expiringSoon, int soonDays, Page<PointHistoryView> rows) {
}
