package com.javaboard.domain.attachment;

/** How an attachment was taken: downloaded as a file, or an original image opened in the browser. */
public enum AccessType {
    DOWNLOAD("다운로드"),
    ORIGINAL("원본 보기");

    private final String label;

    AccessType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
