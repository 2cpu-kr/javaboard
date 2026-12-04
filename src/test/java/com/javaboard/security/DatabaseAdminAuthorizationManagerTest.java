package com.javaboard.security;

import com.javaboard.repository.security.AdminUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DatabaseAdminAuthorizationManagerTest {

    private final AdminUserRepository repository = mock(AdminUserRepository.class);
    private final DatabaseAdminAuthorizationManager manager = new DatabaseAdminAuthorizationManager(repository);

    @Test
    void usesTheSessionChecksAnswerWithoutAnotherQuery() {
        for (var checked : new boolean[] {true, false}) {
            var request = new MockHttpServletRequest("GET", "/admin/dashboard");
            request.setAttribute(CredentialSessionGuard.ADMIN_ACCESS_ATTRIBUTE, checked);
            assertThat(manager.authorize(this::admin, new RequestAuthorizationContext(request)).isGranted()).isEqualTo(checked);
        }
        verifyNoInteractions(repository);
    }

    @Test
    void queriesWhenNoSessionCheckRan() {
        when(repository.existsByIdAndUser_IdAndIsActiveTrueAndUser_StatusAndAdminRoleIn(anyLong(), anyLong(), anyString(), any()))
                .thenReturn(true);
        var request = new MockHttpServletRequest("GET", "/api/admin/settings");
        assertThat(manager.authorize(this::admin, new RequestAuthorizationContext(request)).isGranted()).isTrue();
        verify(repository).existsByIdAndUser_IdAndIsActiveTrueAndUser_StatusAndAdminRoleIn(anyLong(), anyLong(), anyString(), any());
    }

    private UsernamePasswordAuthenticationToken admin() {
        var principal = new DatabaseUserPrincipal(7L, 3L, "someone", "{noop}x", true,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
    }
}
