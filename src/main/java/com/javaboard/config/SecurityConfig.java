package com.javaboard.config;

import com.javaboard.security.CredentialSessionGuard;
import com.javaboard.security.DatabaseAdminAuthorizationManager;
import com.javaboard.security.LastLoginSuccessHandler;
import com.javaboard.security.ProblemAccessDeniedHandler;
import com.javaboard.security.ProblemAuthenticationEntryPoint;
import com.javaboard.security.SecurityFailureAuditor;
import com.javaboard.service.audit.AdminAccessLogService;
import com.javaboard.service.member.LastLoginService;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;

import java.util.Set;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SecurityConfig {

    private static final String LOGIN_FAILURE_URL = "/login?error=true";

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @Order(1)
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, ProblemAuthenticationEntryPoint entryPoint,
                                              ProblemAccessDeniedHandler deniedHandler,
                                              DatabaseAdminAuthorizationManager adminAuthorization,
                                              SecurityFailureAuditor auditor, CredentialSessionGuard credentialGuard)
            throws Exception {
        var auditedEntryPoint = auditor.entryPoint(entryPoint);
        return http
                .securityMatcher("/api/**")
                .addFilterAfter(credentialGuard.filter(), SecurityContextHolderFilter.class)
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/admin/**").access(adminAuthorization)
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(auditedEntryPoint)
                        .accessDeniedHandler(auditor.accessDenied(deniedHandler)))
                .httpBasic(basic -> basic.authenticationEntryPoint(auditedEntryPoint))
                .build();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, DatabaseAdminAuthorizationManager adminAuthorization,
                                            SecurityFailureAuditor auditor, LastLoginService lastLoginService,
                                            AdminAccessLogService auditService, CredentialSessionGuard credentialGuard)
            throws Exception {
        var adminPages = PathPatternRequestMatcher.withDefaults().matcher("/admin/**");
        var html = new MediaTypeRequestMatcher(MediaType.TEXT_HTML);
        html.setIgnoredMediaTypes(Set.of(MediaType.ALL));
        var basic = new BasicAuthenticationEntryPoint();
        basic.setRealmName("Realm");
        var auditedBasic = auditor.entryPoint(basic);
        var loginFailure = auditor.formLogin(new SimpleUrlAuthenticationFailureHandler(LOGIN_FAILURE_URL));
        return http
                // Sessions end once the account's password changes (see CredentialSessionGuard).
                .addFilterAfter(credentialGuard.filter(), SecurityContextHolderFilter.class)
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/login").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs",
                                "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        .requestMatchers("/admin/**").access(adminAuthorization)
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa())
                .exceptionHandling(exceptions -> exceptions
                        .defaultAuthenticationEntryPointFor(auditor.entryPoint(new LoginUrlAuthenticationEntryPoint("/login")),
                                new AndRequestMatcher(adminPages, html))
                        .defaultAuthenticationEntryPointFor(auditedBasic, adminPages)
                        .accessDeniedHandler(auditor.accessDenied(new AccessDeniedHandlerImpl())))
                .formLogin(form -> form
                        .loginPage("/login")
                        // Always land on the dashboard, after recording the last login time and address.
                        // A sign-in whose session cannot remember the password fingerprint fails like a bad password.
                        .successHandler(credentialGuard.rememberOnLogin(
                                new LastLoginSuccessHandler(lastLoginService, auditService, dashboardRedirect()), loginFailure))
                        .failureUrl(LOGIN_FAILURE_URL)
                        // The audited handler preserves the configured failure redirect.
                        .failureHandler(loginFailure)
                        .permitAll())
                .httpBasic(spec -> spec.authenticationEntryPoint(auditedBasic))
                .build();
    }

    private static SimpleUrlAuthenticationSuccessHandler dashboardRedirect() {
        var handler = new SimpleUrlAuthenticationSuccessHandler("/admin/dashboard");
        handler.setAlwaysUseDefaultTargetUrl(true);
        return handler;
    }
}
