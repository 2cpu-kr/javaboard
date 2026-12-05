package com.javaboard.domain.board;

/**
 * A board's votes on posts: whether members may recommend ({@code recommend}) and not recommend
 * ({@code disrecommend}), and whether the list shows the counts.
 */
public record BoardVoting(boolean recommend, boolean disrecommend, boolean showInList) {

    public static final BoardVoting OFF = new BoardVoting(false, false, false);

    public boolean allows(VoteType type) {
        return type == VoteType.UP ? recommend : disrecommend;
    }

    /** Any vote is in use. */
    public boolean any() {
        return recommend || disrecommend;
    }

    /** The list shows a votes column. */
    public boolean listed() {
        return showInList && any();
    }
}
