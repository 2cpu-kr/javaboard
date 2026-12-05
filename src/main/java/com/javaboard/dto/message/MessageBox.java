package com.javaboard.dto.message;

/** The two boxes of a member's messages, with their page address and tab name. */
public enum MessageBox {
    INBOX("inbox", "받은 쪽지함"),
    SENT("sent", "보낸 쪽지함");

    private final String path;
    private final String label;

    MessageBox(String path, String label) {
        this.path = path;
        this.label = label;
    }

    public String path() { return path; }
    public String label() { return label; }
}
