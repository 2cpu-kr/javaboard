package com.javaboard.domain.board;

/**
 * The spare columns of a post (V44) a board skin may keep its own values in ({@link ArticleExtras}): five text
 * columns, two whole numbers (for sorting and ranges, e.g. a price) and a date (e.g. a closing date). A skin names
 * the column of each of its fields; people never see these names.
 */
public enum ExtraColumn {
    TEXT_1(Kind.TEXT), TEXT_2(Kind.TEXT), TEXT_3(Kind.TEXT), TEXT_4(Kind.TEXT), TEXT_5(Kind.TEXT),
    NUMBER_1(Kind.NUMBER), NUMBER_2(Kind.NUMBER),
    DATE_1(Kind.DATE);

    /** What a column holds. */
    public enum Kind { TEXT, NUMBER, DATE }

    /** The longest text a text column holds. */
    public static final int MAX_TEXT_LENGTH = 255;

    private final Kind kind;

    ExtraColumn(Kind kind) {
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
