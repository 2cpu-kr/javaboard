package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** What the app's message form starts with, and its limits. */
@Schema(description = "쪽지 쓰기 화면 값")
public record AppMessageCompose(
        @Schema(description = "받는 사람 닉네임(to나 toKey를 줬을 때)") List<String> recipients,
        @Schema(description = "제목(reply를 줬을 때 \"Re: 원래 제목\")") String title,
        @Schema(description = "한 번에 보낼 수 있는 사람 수") int maxRecipients,
        @Schema(description = "24시간 동안 보낼 수 있는 쪽지 수(받는 사람마다 1통; 새 회원은 작성 제한으로 더 적을 수 있음)") int dailyLimit) {
}
