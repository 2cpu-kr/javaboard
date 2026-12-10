package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;

/** App push for the signed-in member and this device. */
@Schema(description = "앱 푸시 상태")
public record AppPushView(
        @Schema(description = "회원이 앱 푸시를 켬(모든 기기, 웹 알림 설정과 같음)") boolean enabled,
        @Schema(description = "이 기기의 푸시 토큰이 등록됨") boolean registered,
        @Schema(description = "서버에 푸시(FCM)가 설정됨") boolean available) {
}
