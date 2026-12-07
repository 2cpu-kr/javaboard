package com.javaboard.dto.settings;

import com.javaboard.dto.common.MoveDirection;
import io.swagger.v3.oas.annotations.media.Schema;

/** Moves a setting one place in its group ({@code direction}), or else into a group ({@code groupId}, null = 미분류). */
@Schema(description = "설정 위치 변경: direction이 있으면 그룹 안에서 한 칸 이동, 없으면 groupId 그룹의 끝으로 이동(null이면 미분류)")
public record SiteSettingPlaceRequest(
        @Schema(description = "옮길 그룹 id. 비우면 미분류", example = "2")
        Long groupId,
        @Schema(description = "그룹 안에서 한 칸 위(UP) 또는 아래(DOWN)", example = "UP")
        MoveDirection direction
) {
}
