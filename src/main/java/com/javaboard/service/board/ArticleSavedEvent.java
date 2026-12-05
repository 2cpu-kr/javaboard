package com.javaboard.service.board;

import com.javaboard.domain.board.Board;
import com.javaboard.dto.board.ArticleForm;

/**
 * Published by {@link ArticleService} in its transaction once a post was written, replied or edited (after the board's
 * own checks), so other modules can save what came with the form (attachments) or refuse it with a
 * {@code BusinessException}, which undoes the post too.
 *
 * @param created whether the post is new (written or replied) rather than edited
 */
public record ArticleSavedEvent(Board board, Long articleId, Long memberId, ArticleForm form, boolean created) {
}
