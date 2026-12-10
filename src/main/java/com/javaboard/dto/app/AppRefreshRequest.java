package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "토큰 새로 받기 요청")
public record AppRefreshRequest(
        @NotBlank(message = "로그인 유지 토큰이 없습니다.") @Size(max = 100) String refreshToken) {
}
