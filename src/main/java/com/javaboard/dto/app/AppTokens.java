package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** A member app sign-in's tokens: send {@code Authorization: Bearer <accessToken>}; refresh before it runs out. */
@Schema(description = "앱 로그인 토큰")
public record AppTokens(
        @Schema(description = "항상 Bearer", example = "Bearer") String tokenType,
        @Schema(description = "요청마다 Authorization: Bearer 헤더로 보내는 접근 토큰") String accessToken,
        @Schema(description = "접근 토큰이 끝나는 시각") Instant accessTokenExpiresAt,
        @Schema(description = "접근 토큰을 새로 받을 때 쓰는 로그인 유지 토큰(한 번 쓰면 바뀜)") String refreshToken,
        @Schema(description = "로그인 유지 토큰이 끝나는 시각(앱을 쓰면 늘어남)") Instant refreshTokenExpiresAt) {
}
