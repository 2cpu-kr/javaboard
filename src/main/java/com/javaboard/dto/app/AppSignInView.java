package com.javaboard.dto.app;

import com.javaboard.dto.member.MemberCardView;
import io.swagger.v3.oas.annotations.media.Schema;

/** A new app sign-in: its tokens and who signed in. */
@Schema(description = "앱 로그인 결과")
public record AppSignInView(AppTokens tokens, MemberCardView member) {
}
