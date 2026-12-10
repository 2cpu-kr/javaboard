package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "앱 로그인 요청")
public record AppLoginRequest(
        @NotBlank(message = "아이디를 입력하세요.") @Size(max = 100) String username,
        @NotBlank(message = "비밀번호를 입력하세요.") @Size(max = 200) String password,
        @Schema(description = "기기 이름(선택, 예: Galaxy S25)") @Size(max = 100) String deviceName) {
}
