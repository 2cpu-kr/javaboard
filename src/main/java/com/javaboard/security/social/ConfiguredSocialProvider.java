package com.javaboard.security.social;

import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.Optional;

/**
 * A provider configured from {@link SocialProperties}: subclasses give the provider's own endpoints and how to read
 * its user; this adds the credentials, the common callback address and the test endpoint overrides.
 */
public abstract class ConfiguredSocialProvider implements SocialProvider {

    /** Where providers send the browser back to ({@code /login/oauth2/code/<id>}). */
    public static final String REDIRECT_URI = "{baseUrl}/login/oauth2/code/{registrationId}";

    private final String id;
    private final String label;
    private final String mark;
    protected final SocialProperties.Provider settings;

    protected ConfiguredSocialProvider(String id, String label, String mark, SocialProperties properties) {
        this.id = id;
        this.label = label;
        this.mark = mark;
        this.settings = properties.provider(id);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String label() {
        return label;
    }

    @Override
    public String mark() {
        return mark;
    }

    @Override
    public Optional<ClientRegistration> registration() {
        if (!configured()) {
            return Optional.empty();
        }
        var builder = endpoints(ClientRegistration.withRegistrationId(id)
                .clientName(label)
                .clientId(settings.clientId())
                .clientSecret(clientSecret())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(REDIRECT_URI));
        override(settings.authorizationUri(), builder::authorizationUri);
        override(settings.tokenUri(), builder::tokenUri);
        override(settings.userInfoUri(), builder::userInfoUri);
        override(settings.jwkSetUri(), builder::jwkSetUri);
        override(settings.issuerUri(), builder::issuerUri);
        return Optional.of(builder.build());
    }

    /** Whether the credentials this provider needs are set. */
    protected boolean configured() {
        return SocialProperties.Provider.allSet(settings.clientId(), settings.clientSecret());
    }

    protected String clientSecret() {
        return settings.clientSecret();
    }

    /** The provider's endpoints, scopes and user name attribute. */
    protected abstract ClientRegistration.Builder endpoints(ClientRegistration.Builder builder);

    private static void override(String value, java.util.function.Consumer<String> setter) {
        if (StringUtils.hasText(value)) {
            setter.accept(value);
        }
    }

    /** A text attribute of a provider's user, or {@code null}. */
    protected static String text(Map<?, ?> attributes, String name) {
        var value = attributes == null ? null : attributes.get(name);
        return value == null ? null : value.toString();
    }

    /** A nested object attribute, or {@code null}. */
    protected static Map<?, ?> object(Map<?, ?> attributes, String name) {
        return attributes != null && attributes.get(name) instanceof Map<?, ?> nested ? nested : null;
    }
}
