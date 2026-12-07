package com.javaboard.dto.board;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Whether a post is a notice (administrators' notice API); the answer has the same shape. */
public record NoticeRequest(@NotNull(message = "공지 여부를 정하세요.") @Schema(description = "공지로 정하면 true, 해제하면 false") Boolean notice) {
}
