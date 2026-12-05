package com.javaboard.domain.banner;

/**
 * The places on the site where banner groups can be shown. A slot is placed in a template with
 * {@code fragments/banner :: slot('<NAME>')}; a new slot is a constant here plus that one line.
 */
public enum BannerSlot {
    HOME_TOP("홈 상단"),
    SIDEBAR_BOTTOM("사이드바 하단"),
    BOARD_TOP("게시판 상단");

    private final String label;

    BannerSlot(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
