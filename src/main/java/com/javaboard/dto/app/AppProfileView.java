package com.javaboard.dto.app;

import com.javaboard.dto.member.MemberConsentView;
import com.javaboard.dto.member.MemberProfileView;
import com.javaboard.dto.member.SocialLinkView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** The member's own page in the app: profile, email verification, optional agreements and SNS links. */
@Schema(description = "내 정보 화면")
public record AppProfileView(
        @Schema(description = "아이디, 닉네임, 이메일, 가입일, 비밀번호가 있는지(SNS 가입은 없을 수 있음), 아이디를 바꿀 수 있는지(SNS 가입 때 만든 아이디, 한 번)")
        MemberProfileView profile,
        @Schema(description = "이메일 인증을 기다리는 중(인증 메일 다시 보내기 가능)") boolean emailVerificationPending,
        @Schema(description = "선택 동의(마케팅 수신 등)와 동의 여부") List<MemberConsentView> consents,
        @Schema(description = "SNS 연동 상태(available: 지금 연동을 시작할 수 있음)") List<SocialLinkView> social) {
}
