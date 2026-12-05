package com.javaboard.dto.report;

/**
 * One report in the admin list.
 *
 * @param target      "게시글" or "댓글"
 * @param link        the post (or the comment on it), or {@code null} once it is deleted
 * @param summary     the start of its title or text when reported
 * @param author      who wrote it ("탈퇴한 회원" once withdrawn or purged)
 * @param reason      the reason picked, or "기타"
 * @param detail      what the member typed, or {@code null}
 * @param targetCount how many reports its post or comment has
 */
public record BoardReportView(Long id, String reportedAt, String board, String target, String link, String summary,
                              String author, String reporter, String reason, String detail, long targetCount) {
}
