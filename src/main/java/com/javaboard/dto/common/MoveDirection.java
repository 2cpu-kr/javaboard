package com.javaboard.dto.common;

import java.util.List;
import java.util.function.ObjIntConsumer;

/** One place up or down in an ordered list on a screen (the ▲▼ buttons). */
public enum MoveDirection {
    UP, DOWN;

    /**
     * Moves {@code target} one place in {@code ordered} (the list in its current screen order) and writes every item's
     * new position (0, 1, 2…) through {@code position}, so gaps and ties from earlier data disappear. Returns false
     * when it is already first (UP) or last (DOWN), or not in the list; nothing is written then.
     */
    public <T> boolean move(List<T> ordered, T target, ObjIntConsumer<T> position) {
        int from = ordered.indexOf(target);
        int to = this == UP ? from - 1 : from + 1;
        if (from < 0 || to < 0 || to >= ordered.size()) {
            return false;
        }
        var items = new java.util.ArrayList<>(ordered);
        items.set(from, items.get(to));
        items.set(to, target);
        for (int index = 0; index < items.size(); index++) {
            position.accept(items.get(index), index);
        }
        return true;
    }
}
