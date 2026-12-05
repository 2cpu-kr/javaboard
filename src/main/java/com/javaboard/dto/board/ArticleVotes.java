package com.javaboard.dto.board;

import com.javaboard.domain.board.VoteType;

/**
 * The vote buttons of a post: which votes the board uses, the counts, the viewer's own vote ({@code null}: none) and
 * whether the viewer may vote (a signed-in member who did not write it).
 */
public record ArticleVotes(boolean recommend, boolean disrecommend, int recommends, int disrecommends, VoteType mine,
                           boolean canVote) {

    public boolean any() {
        return recommend || disrecommend;
    }
}
