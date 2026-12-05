package com.javaboard.dto.board;

import com.javaboard.domain.board.Board;
import com.javaboard.domain.board.BoardVoting;

/**
 * What a board's pages show about the board itself.
 *
 * @param reports members may report its posts and comments
 */
public record BoardSummary(Long id, String code, String name, String description, Long groupId, String groupName,
                           BoardVoting voting, boolean reports) {

    /** Needs the board's group loaded. */
    public static BoardSummary of(Board board) {
        return new BoardSummary(board.getId(), board.getCode(), board.getName(), board.getDescription(),
                board.getGroup().getId(), board.getGroup().getName(), board.getVoting(),
                board.isReportable());
    }
}
