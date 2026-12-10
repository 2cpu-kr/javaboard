package com.javaboard.dto.app;

import com.javaboard.dto.member.MemberCardView;
import io.swagger.v3.oas.annotations.media.Schema;

/** A member who just signed up in the app, already signed in. */
@Schema(description = "앱 회원가입 결과(바로 로그인됨)")
public record AppRegisteredView(
        AppTokens tokens,
        MemberCardView member,
        @Schema(description = "가입 이메일로 인증 메일을 보냄: 인증해야 쓸 수 있는 기능이 있음") boolean emailVerification) {
}
