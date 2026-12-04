package com.javaboard.service.policy;

/**
 * A site policy shown to everyone (terms of service, privacy policy): its id in URLs ({@code /policies/<id>},
 * {@code /api/admin/policies/<id>}), its title, the {@code site_settings} key holding its text, and whether its footer
 * link is emphasized (the privacy policy, as Korean sites customarily show it).
 */
public record PolicyDocument(String id, String title, String settingKey, boolean emphasized) {
}
