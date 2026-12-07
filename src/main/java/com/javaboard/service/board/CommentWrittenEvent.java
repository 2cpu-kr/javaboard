package com.javaboard.service.board;

/**
 * A comment was written on a post (published in the writing transaction, e.g. for notifications).
 *
 * @param articleAuthorId the post's author, or {@code null} once purged
 * @param parentAuthorId  for a reply, the author of the comment it answers (or {@code null}); {@code null} otherwise
 * @param reply           it answers another comment
 */
public record CommentWrittenEvent(Long boardId, Long commentId, String boardCode, Long articleId, Long articleAuthorId, boolean reply,
                                  Long parentAuthorId, Long authorId, String content) {
}
