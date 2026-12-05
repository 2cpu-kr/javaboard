package com.javaboard.dto.banner;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "배너 통계 설정")
public record BannerSettingsRequest(
        @NotNull(message = "통계 반영 주기를 입력하세요.")
        @Schema(description = "노출·클릭 수를 메모리에 모았다가 DB에 반영하는 주기(초)", example = "60")
        Integer flushSeconds
) {
}
