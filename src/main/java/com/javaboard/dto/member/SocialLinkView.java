package com.javaboard.dto.member;

/**
 * One SNS provider on the member's page: linked (with the shared email and when) or not.
 *
 * @param available   whether the provider is configured now, so linking can start (an existing link of a provider that
 *                    was turned off stays listed and can still be removed)
 */
public record SocialLinkView(String provider, String label, String mark, boolean linked, String email,
                             String connectedAt, boolean available) {
}
