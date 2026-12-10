package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;

/** The member's page after saving; new tokens for this device when the password changed (the old ones stop working). */
@Schema(description = "내 정보 저장 결과")
public record AppProfileSaved(AppProfileView profile,
                              @Schema(description = "비밀번호를 바꿨을 때만: 이 기기의 새 토큰(다른 기기의 로그인은 끝남)") AppTokens tokens) {
}
