package com.javaboard.domain.board;

/**
 * How post text is written: plain text ({@code TEXT}) or through the web editor ({@code RICH}, Tiptap). A board's
 * setting says which form its posts get ({@code boards.content_editor}); each post keeps the format it was saved in
 * ({@code articles.content_format}).
 */
public enum ContentFormat {
    TEXT("텍스트"),
    RICH("웹편집기");

    private final String label;

    ContentFormat(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
