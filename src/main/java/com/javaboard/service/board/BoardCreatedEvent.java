package com.javaboard.service.board;

/**
 * Published by {@link BoardAdminService} in its transaction right after a board is saved, so other modules prepare
 * what a board needs (its partitions on PostgreSQL).
 */
public record BoardCreatedEvent(Long boardId) {
}
