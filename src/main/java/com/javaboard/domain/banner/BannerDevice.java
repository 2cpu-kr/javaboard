package com.javaboard.domain.banner;

/** Which visitors see a banner, decided from the browser's User-Agent like gnuboard's PC/mobile split. */
public enum BannerDevice {
    ALL("모두"),
    PC("PC"),
    MOBILE("모바일");

    private final String label;

    BannerDevice(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean shows(boolean mobile) {
        return this == ALL || (this == MOBILE) == mobile;
    }
}
