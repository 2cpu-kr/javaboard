package com.javaboard.dto.board;

import jakarta.validation.constraints.NotNull;

import java.util.Map;

/** The values of a board's skin settings by name; every setting the skin declares, nothing else. */
public record SkinOptionsRequest(@NotNull(message = "값을 입력하세요.") Map<String, Long> values) {
}
