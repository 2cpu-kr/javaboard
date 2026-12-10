package com.javaboard.dto.app;

import com.javaboard.dto.board.BoardPermissions;
import com.javaboard.dto.board.BoardSummary;
import io.swagger.v3.oas.annotations.media.Schema;

/** A board and what the app user may do there (which buttons to show). */
@Schema(description = "게시판 정보와 내 권한")
public record AppBoardView(BoardSummary board, BoardPermissions permissions, boolean postForm) {
}
