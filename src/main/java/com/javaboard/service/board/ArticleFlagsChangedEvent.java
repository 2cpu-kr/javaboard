package com.javaboard.service.board;

/**
 * A post was made a notice or no longer, or secret or not, by a board manager or an administrator (not an edit, so
 * no {@link ArticleSavedEvent}); published in that transaction, e.g. for what keeps copies of lists.
 */
public record ArticleFlagsChangedEvent(Long boardId, Long articleId) {
}
