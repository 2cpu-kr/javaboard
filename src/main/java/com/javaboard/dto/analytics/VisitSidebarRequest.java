package com.javaboard.dto.analytics;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "사이드바 방문자 수 표시 설정")
public record VisitSidebarRequest(
        @NotNull(message = "표시 여부를 보내세요.")
        @Schema(description = "공개 화면 사이드바에 오늘·이번 달 방문자 수를 보여 줄지", example = "true")
        Boolean show
) {
}
