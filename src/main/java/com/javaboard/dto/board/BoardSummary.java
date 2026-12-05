package com.javaboard.dto.board;

import com.javaboard.domain.board.Board;

/** What a board's pages show about the board itself. */
public record BoardSummary(Long id, String code, String name, String description, Long groupId, String groupName) {

    /** Needs the board's group loaded. */
    public static BoardSummary of(Board board) {
        return new BoardSummary(board.getId(), board.getCode(), board.getName(), board.getDescription(),
                board.getGroup().getId(), board.getGroup().getName());
    }
}
