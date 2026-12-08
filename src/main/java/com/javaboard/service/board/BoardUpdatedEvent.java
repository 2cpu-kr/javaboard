package com.javaboard.service.board;

/** An administrator saved a board's settings, published in that transaction. */
public record BoardUpdatedEvent(Long boardId) {
}
