package com.javaboard.domain.point;

/** The kind of a point entry ({@code point_histories.entry_type}). */
public enum PointEntryType {
    /** Points given for an action (sign-in, a post, a message...). */
    EARN("적립"),
    /** Points taken for an action (reading a paid post, a deletion's points). */
    USE("사용"),
    /** Points that reached the end of their validity. */
    EXPIRE("만료"),
    /** Points an administrator gave (or took, when negative). */
    ADJUST("관리자 지급"),
    /** Points given for a post or comment taken back when its author deleted it. */
    CANCEL("회수");

    private final String label;

    PointEntryType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
