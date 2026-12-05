package com.javaboard.dto.board;

import java.util.List;

/** A board group with the boards the viewer may read, for the sidebar menu, the home page and a board's tabs. */
public record BoardMenu(Long groupId, String groupName, List<Item> boards) {

    public record Item(Long id, String code, String name) {
    }
}
