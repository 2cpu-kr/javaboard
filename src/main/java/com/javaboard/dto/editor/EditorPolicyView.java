package com.javaboard.dto.editor;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "웹편집기 허용·금지 정책")
public record EditorPolicyView(
        @Schema(description = "관리자가 켜고 끄는 기능(화면 순서)") List<Feature> features,
        @Schema(description = "언제나 허용되는 문서 구조") List<Rule> alwaysAllowed,
        @Schema(description = "설정과 관계없이 언제나 금지되는 것") List<Rule> alwaysForbidden
) {

    @Schema(description = "웹편집기 기능 하나")
    public record Feature(
            @Schema(description = "기능 이름(설정 값)", example = "image") String key,
            @Schema(description = "화면 이름", example = "이미지") String label,
            @Schema(description = "설명") String description,
            @Schema(description = "서버가 만드는 HTML") String output,
            @Schema(description = "지금 허용 여부") boolean allowed) {
    }

    @Schema(description = "고정 규칙 하나")
    public record Rule(String label, String description) {
    }
}
