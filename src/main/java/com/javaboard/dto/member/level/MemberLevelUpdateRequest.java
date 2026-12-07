package com.javaboard.dto.member.level;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "회원 레벨 변경 요청")
public record MemberLevelUpdateRequest(@NotNull(message = "레벨을 고르세요.") Integer level) {
}
