package com.javaboard.dto.board;

import java.util.List;

/**
 * A board's skin settings for the admin 스킨 설정 dialog: the skin and each setting it declares with its limits and
 * the board's value.
 */
public record SkinOptionsView(String skin, String skinLabel, List<Item> options) {

    public record Item(String name, String label, long min, long max, long value) {
    }
}
