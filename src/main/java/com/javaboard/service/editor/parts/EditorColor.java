package com.javaboard.service.editor.parts;

import java.util.Arrays;
import java.util.Optional;

/**
 * The text colors offered in the editor. A color is kept only as one of these names and written as a class
 * ({@code text-color-red}, defined in {@code src/main/tailwind/site.css}); members never send a color value.
 */
public enum EditorColor {
    RED("red", "빨강"),
    ORANGE("orange", "주황"),
    GREEN("green", "초록"),
    BLUE("blue", "파랑"),
    PURPLE("purple", "보라"),
    GRAY("gray", "회색");

    private final String key;
    private final String label;

    EditorColor(String key, String label) {
        this.key = key;
        this.label = label;
    }

    public String key() {
        return key;
    }

    public String label() {
        return label;
    }

    public String className() {
        return "text-color-" + key;
    }

    public static Optional<EditorColor> of(String key) {
        return Arrays.stream(values()).filter(color -> color.key.equals(key)).findFirst();
    }
}
