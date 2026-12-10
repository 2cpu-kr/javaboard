package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What the app reads when it starts (always answered, even during maintenance).
 *
 * @param updateRequired the version in {@code X-App-Version} is older than {@code minVersion}: only offer the update
 * @param updateAvailable it is older than {@code latestVersion}: suggest the update
 */
@Schema(description = "앱 시작 정보: 버전, 점검, 약관 주소")
public record AppInfoView(
        @Schema(description = "최소 버전(없으면 null)") String minVersion,
        @Schema(description = "최신 버전(없으면 null)") String latestVersion,
        @Schema(description = "보낸 버전이 최소 버전보다 낮음: 강제 업데이트") boolean updateRequired,
        @Schema(description = "보낸 버전이 최신 버전보다 낮음: 업데이트 권장") boolean updateAvailable,
        @Schema(description = "점검 중") boolean maintenance,
        @Schema(description = "점검 안내문(점검 중일 때)") String maintenanceMessage,
        @Schema(description = "안드로이드 업데이트 주소") String androidStoreUrl,
        @Schema(description = "iOS 업데이트 주소") String iosStoreUrl,
        @Schema(description = "이용약관 웹 주소(사이트 기준 경로)", example = "/policies/terms") String termsUrl,
        @Schema(description = "개인정보처리방침 웹 주소(사이트 기준 경로)", example = "/policies/privacy") String privacyUrl) {
}
