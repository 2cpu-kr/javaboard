package com.javaboard.domain.banner;

/** An uploaded image with an optional link, or a Google AdSense unit (ids only: the site writes the tag itself). */
public enum BannerType {
    IMAGE("이미지"),
    ADSENSE("애드센스");

    private final String label;

    BannerType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
