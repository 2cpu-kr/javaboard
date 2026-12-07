package com.javaboard.dto.board;

/** The administrators' notice screen of a board: the board and one page of its list. */
public record BoardNoticePage(BoardSummary board, ArticleListView list) {
}
