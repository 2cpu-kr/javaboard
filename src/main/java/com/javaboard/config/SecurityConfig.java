package com.javaboard.config;

import com.javaboard.security.SessionAccountGuard;
import com.javaboard.security.DatabaseAdminAuthorizationManager;
import com.javaboard.security.LandingPageSuccessHandler;
import com.javaboard.security.LastLoginSuccessHandler;
import com.javaboard.security.LoginAttemptLimiter;
import com.javaboard.security.MemberAuthorizationManager;
import com.javaboard.security.ProblemAccessDeniedHandler;
import com.javaboard.security.ProblemAuthenticationEntryPoint;
import com.javaboard.security.RecentAuthenticationCache;
import com.javaboard.security.SecurityFailureAuditor;
import com.javaboard.security.ThrottledAuthenticationProvider;
import com.javaboard.service.audit.AuditRecorder;
import com.javaboard.service.member.LastLoginService;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.ExceptionMappingAuthenticationFailureHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.header.writers.CacheControlHeadersWriter;
import org.springframework.security.web.header.writers.ContentSecurityPolicyHeaderWriter;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.Map;
import java.util.Set;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SecurityConfig {

    private static final String LOGIN_FAILURE_URL = "/login?error=true";
    private static final String LOGIN_LOCKED_URL = "/login?error=locked";
    public static final String CONTENT_SECURITY_POLICY = "default-src 'self'; script-src 'self'; style-src 'self'; "
            + "img-src 'self' data:; font-src 'self'; connect-src 'self'; object-src 'none'; base-uri 'self'; "
            + "form-action 'self'; frame-ancestors 'none'";

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Password check behind the sign-in attempt limit, shared by form login and HTTP Basic. */
    @Bean
    AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder,
                                                  LoginAttemptLimiter limiter, RecentAuthenticationCache recent) {
        var passwordCheck = new DaoAuthenticationProvider(userDetailsService);
        passwordCheck.setPasswordEncoder(passwordEncoder);
        return new ThrottledAuthenticationProvider(passwordCheck, limiter, recent);
    }

    @Bean
    @Order(1)
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, ProblemAuthenticationEntryPoint entryPoint,
                                              ProblemAccessDeniedHandler deniedHandler,
                                              DatabaseAdminAuthorizationManager adminAuthorization,
                                              SecurityFailureAuditor auditor, SessionAccountGuard sessionAccountGuard)
            throws Exception {
        var auditedEntryPoint = auditor.entryPoint(entryPoint);
        return http
                .securityMatcher("/api/**")
                .addFilterAfter(sessionAccountGuard.filter(), SecurityContextHolderFilter.class)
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
                                            AuditRecorder auditRecorder, SessionAccountGuard sessionAccountGuard,
                                            MemberAuthorizationManager memberAuthorization)
            throws Exception {
        var adminPages = PathPatternRequestMatcher.withDefaults().matcher("/admin/**");
        var memberPages = PathPatternRequestMatcher.withDefaults().matcher("/my/**");
        var paths = PathPatternRequestMatcher.withDefaults();
        // Served from src/main/resources/static, also under their content-hashed names (admin-<md5>.css).
        RequestMatcher adminAssets = paths.matcher(HttpMethod.GET, "/admin/*-ui/**");
        RequestMatcher loginStyles = paths.matcher(HttpMethod.GET, "/login*.css");
        // Styles and scripts of the public pages (sign-up, member pages); they hold no data.
        RequestMatcher siteAssets = paths.matcher(HttpMethod.GET, "/site-ui/**");
        RequestMatcher swaggerUi = new OrRequestMatcher(paths.matcher("/swagger-ui.html"), paths.matcher("/swagger-ui/**"),
                paths.matcher("/v3/api-docs"), paths.matcher("/v3/api-docs/**"), paths.matcher("/v3/api-docs.yaml"));
        var html = new MediaTypeRequestMatcher(MediaType.TEXT_HTML);
        html.setIgnoredMediaTypes(Set.of(MediaType.ALL));
        var basic = new BasicAuthenticationEntryPoint();
        basic.setRealmName("Realm");
        var auditedBasic = auditor.entryPoint(basic);
        // Refused attempts (too many failures) get their own message on the login page.
        var failureRedirect = new ExceptionMappingAuthenticationFailureHandler();
        failureRedirect.setDefaultFailureUrl(LOGIN_FAILURE_URL);
        failureRedirect.setExceptionMappings(Map.of(LockedException.class.getName(), LOGIN_LOCKED_URL));
        var loginFailure = auditor.formLogin(failureRedirect);
        return http
                // Sessions end once the account's password changes (see SessionAccountGuard).
                .addFilterAfter(sessionAccountGuard.filter(), SecurityContextHolderFilter.class)
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/login").permitAll()
                        .requestMatchers(loginStyles, siteAssets).permitAll()
                        .requestMatchers("/register").permitAll()
                        .requestMatchers(HttpMethod.GET, "/").permitAll()
                        // Page scripts and styles hold no data: any signed-in user may load them, without the
                        // per-request administrator lookup below.
                        .requestMatchers(adminAssets).authenticated()
                        .requestMatchers(swaggerUi).permitAll()
                        .requestMatchers("/admin/**").access(adminAuthorization)
                        // Members only: administrators manage their account in the admin area.
                        .requestMatchers(memberPages).access(memberAuthorization)
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa())
                // Only this app's own scripts and styles may run on its pages, so a stray injected tag cannot
                // load or execute anything. Swagger UI (off in production) keeps the browser defaults.
                .headers(headers -> headers
                        .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(
                                new NegatedRequestMatcher(swaggerUi),
                                new ContentSecurityPolicyHeaderWriter(CONTENT_SECURITY_POLICY)))
                        // Pages and data stay uncached; static files keep the long cache set by the resource
                        // handler (their URLs change with their content).
                        .cacheControl(cache -> cache.disable())
                        .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(
                                new NegatedRequestMatcher(new OrRequestMatcher(adminAssets, loginStyles, siteAssets)),
                                new CacheControlHeadersWriter())))
                .exceptionHandling(exceptions -> exceptions
                        .defaultAuthenticationEntryPointFor(auditor.entryPoint(new LoginUrlAuthenticationEntryPoint("/login")),
                                new AndRequestMatcher(new OrRequestMatcher(adminPages, memberPages), html))
                        .defaultAuthenticationEntryPointFor(auditedBasic, adminPages)
                        .accessDeniedHandler(auditor.accessDenied(new AccessDeniedHandlerImpl())))
                .formLogin(form -> form
                        .loginPage("/login")
                        // Administrators land on the dashboard and members on the home page, after recording the
                        // last login time and address.
                        // A sign-in whose session cannot remember the password fingerprint fails like a bad password.
                        .successHandler(sessionAccountGuard.rememberOnLogin(
                                new LastLoginSuccessHandler(lastLoginService, auditRecorder, new LandingPageSuccessHandler()), loginFailure))
                        .failureUrl(LOGIN_FAILURE_URL)
                        // The audited handler preserves the configured failure redirect.
                        .failureHandler(loginFailure)
                        .permitAll())
                .httpBasic(spec -> spec.authenticationEntryPoint(auditedBasic))
                .build();
    }
}
