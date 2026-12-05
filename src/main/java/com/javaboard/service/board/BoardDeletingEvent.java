package com.javaboard.service.board;

/**
 * Published by {@link BoardAdminService} in its transaction just before an empty board is deleted, so other modules
 * remove what still points at it (editor images uploaded for a post never saved).
 */
public record BoardDeletingEvent(Long boardId) {
}
