package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;

/** An SNS the app can offer, and where its browser starts the sign-in. */
@Schema(description = "앱에서 쓸 수 있는 SNS")
public record AppSocialProviderView(
        @Schema(example = "kakao") String id,
        @Schema(example = "카카오") String label,
        @Schema(description = "앱 브라우저로 열 주소(사이트 기준, challenge를 붙임)", example = "/app/social/kakao") String startPath) {
}
