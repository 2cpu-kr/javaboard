package com.javaboard.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Schema(description = "회원 상태 변경 요청")
public record MemberStatusUpdateRequest(
        @NotNull @Pattern(regexp = "ACTIVE|BLOCKED", message = "상태는 ACTIVE 또는 BLOCKED만 지정할 수 있습니다.")
        @Schema(example = "BLOCKED", allowableValues = {"ACTIVE", "BLOCKED"})
        String status
) {
}
