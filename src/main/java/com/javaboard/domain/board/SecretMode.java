package com.javaboard.domain.board;

/** Whether a board's posts and comments may be secret (V39 {@code boards.secret_mode}). */
public enum SecretMode {
    /** Nobody makes them secret (board managers still may, e.g. to hide a post). */
    OFF("안 씀"),
    /** Authors choose for their own posts and comments. */
    OPTIONAL("작성자 선택"),
    /** Every new post and comment is secret. */
    ALWAYS("항상 비밀글");

    private final String label;

    SecretMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Whether something new is secret when its author asked for {@code requested}. */
    public boolean secret(boolean requested) {
        return this == ALWAYS || (this == OPTIONAL && requested);
    }

    /** Authors may turn their own posts and comments secret or back. */
    public boolean authorChooses() {
        return this == OPTIONAL;
    }
}
