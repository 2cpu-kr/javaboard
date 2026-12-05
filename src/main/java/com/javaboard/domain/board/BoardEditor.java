package com.javaboard.domain.board;

/**
 * How a board takes post text: plain text or through the web editor, and how big (KB) each image put in through the
 * editor may be. Switching a board back to text leaves its editor posts as they are until they are edited.
 */
public record BoardEditor(ContentFormat format, int imageMaxKb) {

    public static final BoardEditor TEXT = new BoardEditor(ContentFormat.TEXT, 5120);

    public BoardEditor {
        format = format == null ? ContentFormat.TEXT : format;
    }

    public boolean isRich() {
        return format == ContentFormat.RICH;
    }

    public long imageMaxBytes() {
        return imageMaxKb * 1024L;
    }
}
