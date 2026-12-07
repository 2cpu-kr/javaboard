package com.javaboard.dto.block;

import java.util.List;

/**
 * The Cloudflare Turnstile settings as the bot block screen shows them; the secret key itself never leaves the server.
 *
 * @param hasSecretKey     whether a secret key is saved
 * @param active           whether the check is working (on, both keys, not turned off on the server)
 * @param disabledOnServer turned off with {@code JAVABOARD_TURNSTILE_DISABLED}
 */
public record TurnstileView(boolean enabled, String siteKey, boolean hasSecretKey, List<Place> places, int passHours,
                            String exemptAgents, boolean active, boolean disabledOnServer) {

    /** A place the check can be asked for. */
    public record Place(String id, String label, boolean checked) {
    }
}
