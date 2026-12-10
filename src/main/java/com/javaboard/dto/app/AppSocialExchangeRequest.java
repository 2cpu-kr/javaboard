package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Trading the code an SNS sign-in in the app's browser handed over, with the verifier behind its challenge. */
@Schema(description = "SNS 로그인 코드 교환 요청")
public record AppSocialExchangeRequest(
        @Schema(description = "앱 주소로 받은 code") @NotBlank(message = "코드가 없습니다.") @Size(max = 100) String code,
        @Schema(description = "시작할 때 보낸 challenge의 원래 값(PKCE code_verifier, 43~128자)")
        @NotBlank(message = "확인 값이 없습니다.") @Size(max = 128) String verifier,
        @Schema(description = "기기 이름(선택)") @Size(max = 100) String deviceName) {
}
