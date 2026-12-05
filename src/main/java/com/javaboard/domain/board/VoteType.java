package com.javaboard.domain.board;

/** A member's vote on a post: recommend (추천) or not recommend (비추천). */
public enum VoteType {
    UP("추천"), DOWN("비추천");

    private final String label;

    VoteType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
