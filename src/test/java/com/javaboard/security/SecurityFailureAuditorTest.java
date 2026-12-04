package com.javaboard.security;

import com.javaboard.service.audit.AdminAccessLogService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class SecurityFailureAuditorTest {

    private final AdminAccessLogService auditService = mock(AdminAccessLogService.class);
    private final SecurityFailureAuditor auditor = new SecurityFailureAuditor(auditService, 2);

    @Test
    void floodsFromOneAddressAreAuditedOnlyUpToTheLimit() throws Exception {
        var entryPoint = auditor.entryPoint((request, response, exception) -> response.setStatus(401));
        for (int i = 0; i < 5; i++) {
            entryPoint.commence(request("203.0.113.7"), new MockHttpServletResponse(),
                    new InsufficientAuthenticationException("anonymous"));
        }
        entryPoint.commence(request("203.0.113.8"), new MockHttpServletResponse(),
                new InsufficientAuthenticationException("anonymous"));

        verify(auditService, times(2)).recordSecurityFailure(any(), any(), any(), eq("203.0.113.7"), any());
        verify(auditService, times(1)).recordSecurityFailure(any(), any(), any(), eq("203.0.113.8"), any());
    }

    private static MockHttpServletRequest request(String ipAddress) {
        var request = new MockHttpServletRequest("GET", "/admin/dashboard");
        request.setRemoteAddr(ipAddress);
        return request;
    }
}
