package com.javaboard.security;

import com.javaboard.security.admin.AdminAccess;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 401 for the admin API as a problem body. The Basic challenge is sent only while the server accepts HTTP Basic there
 * ({@link AdminAccess#httpBasic()}), so a browser shows no password box for an address that never takes one.
 */
@Component
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final SecurityProblemWriter writer;
    private final AdminAccess access;

    ProblemAuthenticationEntryPoint(SecurityProblemWriter writer, AdminAccess access) {
        this.writer = writer;
        this.access = access;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        if (access.httpBasic()) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"Realm\"");
        }
        writer.write(request, response, HttpStatus.UNAUTHORIZED, "인증이 필요합니다.");
    }
}
