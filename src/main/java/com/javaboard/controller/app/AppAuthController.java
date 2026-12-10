package com.javaboard.controller.app;

import com.javaboard.dto.app.AppInfoView;
import com.javaboard.dto.app.AppLoginRequest;
import com.javaboard.dto.app.AppRefreshRequest;
import com.javaboard.dto.app.AppSignInView;
import com.javaboard.dto.app.AppTokens;
import com.javaboard.dto.member.MemberCardView;
import com.javaboard.exception.BusinessException;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.security.SecurityFailureAuditor;
import com.javaboard.security.app.AppGate;
import com.javaboard.security.app.AppSignIn;
import com.javaboard.security.app.AppTokenAuthentication;
import com.javaboard.service.app.AppSessionService;
import com.javaboard.service.app.AppSettings;
import com.javaboard.service.member.MemberCardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/** The member app's start: app information, sign-in, refreshing the tokens, signing out and who is signed in. */
@RestController
@Tag(name = "App - Sign-in", description = "회원 앱: 시작 정보, 로그인, 토큰 갱신, 로그아웃")
public class AppAuthController {

    private final AppSettings settings;
    private final AppSignIn signIn;
    private final AppSessionService sessions;
    private final MemberCardService cards;

    public AppAuthController(AppSettings settings, AppSignIn signIn, AppSessionService sessions, MemberCardService cards) {
        this.settings = settings;
        this.signIn = signIn;
        this.sessions = sessions;
        this.cards = cards;
    }

    @GetMapping(value = AppGate.INFO, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "앱 시작 정보", description = "최소·최신 버전, 점검 여부와 안내문, 스토어 주소, 약관 주소. "
            + "X-App-Version 헤더로 앱 버전을 보내면 업데이트가 필요한지 알려 줍니다. 점검 중에도 응답합니다.")
    public AppInfoView info(@RequestHeader(value = AppGate.VERSION_HEADER, required = false) String version) {
        return settings.info(version);
    }

    @PostMapping(value = AppSignIn.PATH, consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "로그인", description = "회원 아이디·비밀번호로 로그인하고 토큰을 받습니다. 웹과 같은 로그인 시도 제한이 "
            + "적용됩니다(차단 중 429). 관리자 계정은 쓸 수 없습니다.")
    public AppSignInView login(@Valid @RequestBody AppLoginRequest login, HttpServletRequest request,
                               HttpServletResponse response) throws IOException, ServletException {
        return signIn.signIn(login, request, response);
    }

    @PostMapping(value = "/api/v1/auth/refresh", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "토큰 새로 받기", description = "로그인 유지 토큰으로 새 접근 토큰과 새 로그인 유지 토큰을 받습니다. "
            + "쓴 토큰은 더 쓸 수 없습니다. 401이면 다시 로그인합니다.")
    public AppTokens refresh(@Valid @RequestBody AppRefreshRequest refresh, HttpServletRequest request) {
        return sessions.refresh(refresh.refreshToken(), request.getRemoteAddr(), SecurityFailureAuditor.userAgent(request));
    }

    @PostMapping("/api/v1/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "로그아웃", description = "이 기기의 로그인을 끝냅니다(두 토큰 모두 못 씀).")
    public void logout(HttpServletRequest request) {
        sessions.signOut(AppTokenAuthentication.sessionId(request)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.")));
    }

    @GetMapping(value = "/api/v1/me", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "내 정보", description = "로그인한 회원의 아이디, 닉네임, 레벨, 그룹")
    public MemberCardView me(@AuthenticationPrincipal DatabaseUserPrincipal principal) {
        return cards.card(principal.getUserId(), false)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."));
    }
}
