package com.javaboard.service.policy;

/**
 * A site policy shown to everyone: its id in URLs ({@code /policies/<id>}, {@code /api/admin/policies/<id>}; also the
 * {@code user_consents.consent_type} of a member's agreement), its title, the {@code site_settings} key holding its
 * text, whether it is linked in the footer and emphasized there (the privacy policy, as Korean sites customarily show
 * it), and how it is agreed to.
 */
public record PolicyDocument(String id, String title, String settingKey, boolean inFooter, boolean emphasized,
                             PolicyConsent consent) {

    /** The site setting that switches an optional agreement on ({@code policy.<id>.enabled}). */
    public String enabledKey() {
        return settingKey + ".enabled";
    }

    public boolean optional() {
        return consent == PolicyConsent.OPTIONAL;
    }
}
