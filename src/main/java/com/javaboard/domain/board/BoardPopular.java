package com.javaboard.domain.board;

import com.javaboard.domain.popular.PopularReason;

import java.util.Optional;

/**
 * Whether a board's posts become popular posts (인기글) and when: as soon as the recommends reach
 * {@code minRecommends} or the views reach {@code minViews}; 0 leaves that criterion out.
 */
public record BoardPopular(boolean enabled, int minRecommends, int minViews) {

    public static final BoardPopular OFF = new BoardPopular(false, 0, 0);

    public BoardPopular {
        if (minRecommends < 0 || minViews < 0) {
            throw new IllegalArgumentException("popular post minimums must not be negative");
        }
    }

    /** Why a post with these counts is popular, recommends first; empty when it is not. */
    public Optional<PopularReason> reason(int recommends, int views) {
        if (!enabled) {
            return Optional.empty();
        }
        if (minRecommends > 0 && recommends >= minRecommends) {
            return Optional.of(PopularReason.RECOMMEND);
        }
        if (minViews > 0 && views >= minViews) {
            return Optional.of(PopularReason.VIEW);
        }
        return Optional.empty();
    }
}
