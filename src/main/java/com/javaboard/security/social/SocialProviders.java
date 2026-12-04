package com.javaboard.security.social;

import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * All {@link SocialProvider} beans, in their {@code @Order}, and the client registrations of those that are configured
 * (Spring Security's OAuth2 login reads them here). Templates list the buttons with
 * {@code ${@socialProviders.enabled()}}; with no provider configured there are none and the SNS section is hidden.
 */
@Component("socialProviders")
public class SocialProviders implements ClientRegistrationRepository {

    private final List<SocialProvider> providers;

    public SocialProviders(List<SocialProvider> providers) {
        this.providers = List.copyOf(providers);
    }

    /** The providers people can sign in with now (configured). */
    public List<SocialProvider> enabled() {
        return providers.stream().filter(provider -> provider.registration().isPresent()).toList();
    }

    /** Any known provider by id, configured or not (an existing link stays listed after its provider is turned off). */
    public Optional<SocialProvider> find(String id) {
        return providers.stream().filter(provider -> provider.id().equals(id)).findFirst();
    }

    /** The name shown for a provider id; the id itself for one that no longer exists. */
    public String label(String id) {
        return find(id).map(SocialProvider::label).orElse(id);
    }

    @Override
    public ClientRegistration findByRegistrationId(String registrationId) {
        return find(registrationId).flatMap(SocialProvider::registration).orElse(null);
    }
}
