package com.javaboard.domain.board;

/** Where a board shows a post's image attachments: above the text or below it. */
public enum ImagePosition {
    TOP("본문 위"),
    BOTTOM("본문 아래");

    private final String label;

    ImagePosition(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
