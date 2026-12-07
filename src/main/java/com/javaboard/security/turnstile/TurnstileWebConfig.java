package com.javaboard.security.turnstile;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Puts {@link TurnstileInterceptor} in front of every page except the check itself and the APIs. */
@Configuration(proxyBeanMethods = false)
public class TurnstileWebConfig implements WebMvcConfigurer {

    private final TurnstileGate gate;
    private final TurnstileSettings settings;

    public TurnstileWebConfig(TurnstileGate gate, TurnstileSettings settings) {
        this.gate = gate;
        this.settings = settings;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new TurnstileInterceptor(gate, settings))
                .excludePathPatterns(TurnstileGate.CHALLENGE, "/api/**", "/error");
    }
}
