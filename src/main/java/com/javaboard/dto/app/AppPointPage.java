package com.javaboard.dto.app;

import com.javaboard.dto.point.MemberPoints;
import com.javaboard.dto.point.PointHistoryView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** The member's points for the app: balance, what expires soon, and one page of the history. */
@Schema(description = "내 포인트")
public record AppPointPage(long balance,
                           @Schema(description = "soonDays일 안에 소멸할 포인트") long expiringSoon, int soonDays,
                           List<PointHistoryView> rows, long total, int page, int totalPages) {

    public static AppPointPage of(MemberPoints points) {
        var rows = points.rows();
        return new AppPointPage(points.balance(), points.expiringSoon(), points.soonDays(), rows.getContent(),
                rows.getTotalElements(), rows.getNumber() + 1, Math.max(rows.getTotalPages(), 1));
    }
}
