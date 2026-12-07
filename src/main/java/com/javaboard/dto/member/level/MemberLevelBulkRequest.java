package com.javaboard.dto.member.level;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Members at {@code from} or above move to {@code to}. */
@Schema(description = "회원 레벨 일괄 변경 요청")
public record MemberLevelBulkRequest(@NotNull(message = "레벨을 고르세요.") Integer from,
                                     @NotNull(message = "바꿀 레벨을 고르세요.") Integer to) {
}
