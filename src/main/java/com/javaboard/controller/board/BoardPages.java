package com.javaboard.controller.board;

import com.javaboard.domain.board.Board;
import com.javaboard.dto.board.BoardMenu;
import com.javaboard.security.DatabaseUserPrincipal;

import java.util.List;

/** Small helpers shared by the board page controllers. */
final class BoardPages {

    private BoardPages() {
    }

    /** The readable boards of the board's group, shown as tabs above its pages. */
    static List<BoardMenu.Item> tabs(List<BoardMenu> menu, Board board) {
        return menu.stream().filter(group -> group.groupId().equals(board.getGroup().getId()))
                .findFirst().map(BoardMenu::boards).orElse(List.of());
    }

    /** The signed-in member's id, or {@code null} for visitors and administrators. */
    static Long memberId(DatabaseUserPrincipal principal) {
        return principal == null || principal.getAdminUserId() != null ? null : principal.getUserId();
    }
}
