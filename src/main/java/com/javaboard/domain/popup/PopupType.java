package com.javaboard.domain.popup;

/** How a popup opens: its own browser window, or a layer over the page (also the fallback for blocked windows and phones). */
public enum PopupType {
    WINDOW("새 창"),
    LAYER("레이어");

    private final String label;

    PopupType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
