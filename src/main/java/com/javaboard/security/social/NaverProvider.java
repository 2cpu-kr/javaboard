package com.javaboard.security.social;

import org.springframework.core.annotation.Order;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

/** 네이버 로그인: the user info answer wraps the user in {@code response} (id, email, nickname). */
@Component
@Order(1)
public class NaverProvider extends ConfiguredSocialProvider {

    public NaverProvider(SocialProperties properties) {
        super("naver", "네이버", "N", properties);
    }

    @Override
    protected ClientRegistration.Builder endpoints(ClientRegistration.Builder builder) {
        return builder
                .authorizationUri("https://nid.naver.com/oauth2.0/authorize")
                .tokenUri("https://nid.naver.com/oauth2.0/token")
                .userInfoUri("https://openapi.naver.com/v1/nid/me")
                .userNameAttributeName("response");
    }

    @Override
    public SocialProfile profile(OAuth2User user) {
        var response = object(user.getAttributes(), "response");
        return new SocialProfile(id(), text(response, "id"), text(response, "email"), text(response, "nickname"));
    }
}
