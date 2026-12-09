package com.javaboard.domain.board;

/** Where a board's post notice is shown on its posts (V45 {@code boards.post_notice_position}). */
public enum PostNoticePosition {
    NONE("사용 안 함"), TOP("글 위"), BOTTOM("글 아래"), BOTH("글 위·아래");

    private final String label;

    PostNoticePosition(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean top() {
        return this == TOP || this == BOTH;
    }

    public boolean bottom() {
        return this == BOTTOM || this == BOTH;
    }
}
