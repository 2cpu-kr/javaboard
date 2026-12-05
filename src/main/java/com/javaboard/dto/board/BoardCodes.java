package com.javaboard.dto.board;

import java.util.Locale;

/** The format of board and board group codes, which appear in addresses ({@code /boards/free}). */
public final class BoardCodes {

    public static final String PATTERN = "^[a-z][a-z0-9_]{1,29}$";
    public static final String MESSAGE = "코드는 영문 소문자로 시작하고, 영문 소문자·숫자·밑줄로 2~30자여야 합니다.";

    private BoardCodes() {
    }

    /** Trimmed and lower-cased; null stays null. */
    public static String normalize(String code) {
        return code == null ? null : code.strip().toLowerCase(Locale.ROOT);
    }

    /** Trimmed, or null when blank. */
    public static String optional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
