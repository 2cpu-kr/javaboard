package com.javaboard.service.board;

/**
 * Published by {@link ArticleService#delete} in its transaction just before a post goes, after the board's own checks,
 * so other modules can refuse it (throw a {@code BusinessException}) or remove what belongs to the post.
 *
 * @param byAuthor whether the post's own author deletes it (otherwise a board manager)
 */
public record ArticleDeletingEvent(Long boardId, Long articleId, Long memberId, boolean byAuthor) {
}
