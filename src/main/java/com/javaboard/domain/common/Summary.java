package com.javaboard.domain.common;

/** The start of a title or text kept with a record (reports, notifications): one line, cut with "…". */
public final class Summary {

    private Summary() {
    }

    /** Runs of white space made one space, trimmed, at most {@code max} characters (the last one "…" when cut). */
    public static String of(String text, int max) {
        var line = text == null ? "" : text.strip().replaceAll("\\s+", " ");
        return line.length() <= max ? line : line.substring(0, max - 1) + "…";
    }
}
