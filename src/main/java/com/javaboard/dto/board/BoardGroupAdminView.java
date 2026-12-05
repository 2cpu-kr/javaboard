package com.javaboard.dto.board;

import io.swagger.v3.oas.annotations.media.Schema;

/** One group in the board group management list; a group with boards cannot be deleted. */
@Schema(description = "게시판 그룹 관리 항목")
public record BoardGroupAdminView(Long id, String code, String name, int sortOrder, boolean active, long boardCount,
                                  String createdAt) {
}
