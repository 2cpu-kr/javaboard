package com.javaboard.service.point;

/**
 * An administrator gave a member points (negative: took them), published in the grant's transaction (e.g. for the
 * member's notification).
 *
 * @param adminUserId the administrator's account ({@code users.id})
 * @param historyId   the point history entry
 */
public record PointGrantedEvent(Long userId, Long adminUserId, Long historyId, long points, String reason) {
}
