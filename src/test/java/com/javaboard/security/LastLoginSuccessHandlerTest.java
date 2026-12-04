package com.javaboard.security;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.service.audit.AuditRecorder;
import com.javaboard.service.member.LastLoginService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class LastLoginSuccessHandlerTest {

    private final LastLoginService lastLoginService = mock(LastLoginService.class);
    private final AuditRecorder auditService = mock(AuditRecorder.class);
    private final AuthenticationSuccessHandler delegate = mock(AuthenticationSuccessHandler.class);
    private final LastLoginSuccessHandler handler = new LastLoginSuccessHandler(lastLoginService, auditService,
            AuditAction.LOGIN_SUCCESS, delegate);

    @Test
    void recordsTheSignInAndThenRedirects() throws Exception {
        var request = request();
        var response = new MockHttpServletResponse();
        var authentication = authentication();

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(lastLoginService).record(7L, "198.51.100.23");
        verify(auditService).recordLoginSuccess(AuditAction.LOGIN_SUCCESS, 7L, 3L, "198.51.100.23", "Mozilla/5.0 test", null);
        verify(delegate).onAuthenticationSuccess(request, response, authentication);
    }

    @Test
    void aFailedWriteDoesNotBlockTheSignIn() throws Exception {
        doThrow(new IllegalStateException("database unavailable")).when(lastLoginService).record(anyLong(), any());
        var request = request();
        var response = new MockHttpServletResponse();
        var authentication = authentication();

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(delegate).onAuthenticationSuccess(request, response, authentication);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void aFailedAuditDoesNotBlockTheSignIn() throws Exception {
        doThrow(new IllegalStateException("database unavailable")).when(auditService)
                .recordLoginSuccess(any(), anyLong(), any(), any(), any(), any());
        var request = request();
        var response = new MockHttpServletResponse();
        var authentication = authentication();

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(lastLoginService).record(7L, "198.51.100.23");
        verify(delegate).onAuthenticationSuccess(request, response, authentication);
    }

    private static MockHttpServletRequest request() {
        var request = new MockHttpServletRequest("POST", "/login");
        request.setRemoteAddr("198.51.100.23");
        request.addHeader("User-Agent", "Mozilla/5.0 test");
        return request;
    }

    private static UsernamePasswordAuthenticationToken authentication() {
        var principal = new DatabaseUserPrincipal(7L, 3L, "someone", "{noop}x", true, List.of());
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
    }
}
