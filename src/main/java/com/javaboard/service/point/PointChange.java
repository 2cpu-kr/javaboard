package com.javaboard.service.point;

import com.javaboard.domain.point.PointEntryType;
import com.javaboard.domain.point.PointReason;

/**
 * One change to apply to a member's points ({@link PointLedger#apply}).
 *
 * @param refId          what it is for (post, comment or message id, the date of a sign-in, …)
 * @param boardId        the board it happened on, or {@code null}
 * @param description    shown in the history; {@code null} = the reason's label
 * @param once           whether the member gets it only once for this reason and target ({@code point_once})
 * @param requireBalance whether a charge is refused when the member has too few points (instead of going negative)
 */
public record PointChange(Long userId, PointEntryType type, long delta, PointReason reason, String refId, Long boardId,
                          String description, boolean once, boolean requireBalance) {

    /** A member earns (or, negative, pays) points once for this reason and target. */
    public static PointChange once(Long userId, long delta, PointReason reason, String refId, Long boardId) {
        return new PointChange(userId, delta >= 0 ? PointEntryType.EARN : PointEntryType.USE, delta, reason, refId,
                boardId, null, true, false);
    }

    /** {@link #once} refused when the member cannot pay it. */
    public PointChange payable() {
        return new PointChange(userId, type, delta, reason, refId, boardId, description, once, true);
    }

    String text() {
        return description == null ? reason.label() : description;
    }
}
