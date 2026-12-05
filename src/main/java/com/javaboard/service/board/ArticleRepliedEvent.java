package com.javaboard.service.board;

/**
 * A reply post was written under a post (published in the writing transaction, e.g. for notifications).
 *
 * @param parentAuthorId the answered post's author, or {@code null} once purged
 */
public record ArticleRepliedEvent(Long replyId, String boardCode, Long parentAuthorId, Long authorId, String title) {
}
