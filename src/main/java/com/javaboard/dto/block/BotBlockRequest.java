package com.javaboard.dto.block;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "봇 차단 설정 저장 요청")
public record BotBlockRequest(
        @NotNull(message = "차단할 User-Agent 목록을 보내세요(없으면 빈 문자열).")
        @Size(max = 30000, message = "차단할 User-Agent 목록은 30,000자까지 입력할 수 있습니다.")
        @Schema(description = "차단할 User-Agent, 한 줄에 하나. 요청의 User-Agent에 포함되면(대소문자 무시) 403", example = "python-requests\nAhrefsBot")
        String userAgents,
        @Schema(description = "User-Agent가 없는 요청도 차단") boolean blockEmpty,
        @NotNull(message = "robots.txt 내용을 보내세요.")
        @Size(max = 20000, message = "robots.txt는 10,000자까지 입력할 수 있습니다.")
        @Schema(description = "/robots.txt 내용", example = "User-agent: *\nDisallow: /admin/")
        String robotsTxt
) {
}
