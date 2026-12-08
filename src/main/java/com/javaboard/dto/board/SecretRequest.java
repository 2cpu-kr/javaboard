package com.javaboard.dto.board;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Whether a post is secret (administrators' secret post API); the answer has the same shape. */
public record SecretRequest(@NotNull(message = "비밀글 여부를 정하세요.") @Schema(description = "비밀글로 하면 true, 해제하면 false") Boolean secret) {
}
