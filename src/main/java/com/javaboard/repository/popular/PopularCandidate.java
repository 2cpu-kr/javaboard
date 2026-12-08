package com.javaboard.repository.popular;

import com.javaboard.domain.board.BoardPopular;

/** A post that may become popular: its counts and its board's criteria. */
public record PopularCandidate(Long articleId, Long boardId, int recommends, int views, BoardPopular criteria) {

    public PopularCandidate(Long articleId, Long boardId, int recommends, int views, boolean enabled,
                            int minRecommends, int minViews) {
        this(articleId, boardId, recommends, views, new BoardPopular(enabled, minRecommends, minViews));
    }
}
