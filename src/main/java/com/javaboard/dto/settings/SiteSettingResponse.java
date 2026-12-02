package com.javaboard.dto.settings;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "사이트 설정 조회 응답")
public record SiteSettingResponse(
        @Schema(description = "설정 키", example = "point.enabled")
        String settingKey,
        @Schema(description = "문자열로 저장된 설정 값", example = "false")
        String settingValue,
        @Schema(description = "설정 값의 유형", example = "BOOLEAN")
        String valueType,
        @Schema(description = "설정 설명", example = "포인트 시스템 사용 여부")
        String description,
        @Schema(description = "마지막 수정 시각", example = "2026-12-02T00:00:00Z")
        Instant updatedAt
) {
}
