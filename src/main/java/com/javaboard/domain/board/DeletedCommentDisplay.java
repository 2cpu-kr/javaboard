package com.javaboard.domain.board;

/**
 * Values of {@code boards.deleted_comment_display}: how a board shows a deleted comment that still has replies (one
 * without replies is removed outright).
 */
public enum DeletedCommentDisplay {
    /** In its place, "삭제된 댓글입니다." with the replies under it. */
    SHOW_TEXT,
    /** Left out with no trace; its replies are still shown. */
    HIDE
}
