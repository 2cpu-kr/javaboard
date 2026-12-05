package com.javaboard.service.settings;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * A list setting typed one item per line (report reasons, blocked User-Agents): lines trimmed, in order, without blanks
 * or repeats. {@code sameKey} says when two lines are the same item (e.g. ignoring case) and returns {@code null} for a
 * line to leave out. Empty when a line is longer than {@code maxLength} or more than {@code maxItems} remain.
 */
public final class SettingLines {

    private SettingLines() {
    }

    public static Optional<List<String>> parse(String value, int maxItems, int maxLength, Function<String, String> sameKey) {
        var items = new ArrayList<String>();
        var keys = new HashSet<String>();
        for (var line : (value == null ? "" : value).split("\\R")) {
            var item = line.strip();
            if (item.length() > maxLength) {
                return Optional.empty();
            }
            if (item.isEmpty()) {
                continue;
            }
            var key = sameKey.apply(item);
            if (key != null && keys.add(key)) {
                items.add(item);
            }
        }
        return items.size() > maxItems ? Optional.empty() : Optional.of(List.copyOf(items));
    }

    /** The stored form of a list: one item per line. */
    public static String join(List<String> items) {
        return String.join("\n", items);
    }
}
