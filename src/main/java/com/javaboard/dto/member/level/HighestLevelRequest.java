package com.javaboard.dto.member.level;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "최고 레벨 변경 요청")
public record HighestLevelRequest(
        @NotNull(message = "최고 레벨을 입력하세요.") @Min(value = 2, message = "최고 레벨은 2~100이어야 합니다.")
        @Max(value = 100, message = "최고 레벨은 2~100이어야 합니다.")
        Integer highest
) {
}
