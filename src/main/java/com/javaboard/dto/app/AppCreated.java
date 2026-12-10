package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "새로 만든 글·댓글의 id")
public record AppCreated(Long id) {
}
