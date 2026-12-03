package com.javaboard.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "회원그룹 변경 요청. 보낸 활성 그룹 목록으로 교체합니다(추가·삭제). 빈 목록이면 활성 그룹을 모두 뺍니다. 비활성 그룹 소속은 유지됩니다.")
public record MemberGroupsUpdateRequest(
        @NotNull @Size(max = 20)
        @Schema(example = "[\"COMPANY\", \"SELLER\"]")
        List<@NotBlank String> groupCodes
) {
}
