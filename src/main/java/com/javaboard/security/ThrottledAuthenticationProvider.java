package com.javaboard.security;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

/**
 * Puts {@link LoginAttemptLimiter} in front of the password check, so form login and HTTP Basic share one limit.
 * A refused attempt fails with {@link LockedException} before the password is checked, and is not counted again.
 * A username and password that signed in recently are answered from {@link RecentAuthenticationCache} without
 * another BCrypt check.
 * <p>
 * A sign-in page accepts only its own {@link AccountKind} ({@link SignInDetails}): an account of the other kind fails
 * exactly like a wrong password, counted as a failure and with the same message, so neither the answer nor the
 * attempt limit shows that the password was right or which kind the account is.
 */
public class ThrottledAuthenticationProvider implements AuthenticationProvider {

    private final AuthenticationProvider delegate;
    private final LoginAttemptLimiter limiter;
    private final RecentAuthenticationCache recent;

    public ThrottledAuthenticationProvider(AuthenticationProvider delegate, LoginAttemptLimiter limiter,
                                           RecentAuthenticationCache recent) {
        this.delegate = delegate;
        this.limiter = limiter;
        this.recent = recent;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String username = authentication.getName();
        String ipAddress = authentication.getDetails() instanceof WebAuthenticationDetails details
                ? details.getRemoteAddress() : null;
        if (limiter.isLocked(username, ipAddress)) {
            throw new LockedException("Too many failed sign-in attempts");
        }
        var result = recent.find(authentication);
        boolean fresh = result == null;
        if (fresh) {
            try {
                result = delegate.authenticate(authentication);
            } catch (AuthenticationException e) {
                limiter.recordFailure(username, ipAddress);
                throw e;
            }
        }
        if (result == null) {
            return null;
        }
        if (authentication.getDetails() instanceof SignInDetails details && !details.accountKind().matches(result)) {
            limiter.recordFailure(username, ipAddress);
            throw new BadCredentialsException("Bad credentials");
        }
        if (fresh) {
            limiter.recordSuccess(username);
            recent.remember(authentication, result);
        }
        return result;
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return delegate.supports(authentication);
    }
}
