package com.javaboard.service.mail;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MailSettingsTest {

    @Test
    void mailIsOnOnlyWithAHostASenderAndASiteAddress() {
        var on = new MailSettings("smtp.example.test", "Javaboard <no-reply@example.test>", "https://board.example.test/");
        assertThat(on.configured()).isTrue();
        assertThat(on.link("/login")).isEqualTo("https://board.example.test/login");
        assertThat(new MailSettings("", "no-reply@example.test", "https://board.example.test").configured()).isFalse();
        assertThat(new MailSettings("smtp.example.test", "not an address", "https://board.example.test").configured()).isFalse();
        assertThat(new MailSettings("smtp.example.test", "no-reply@example.test", "").configured()).isFalse();
    }

    @Test
    void theSiteAddressIsAnHttpOriginWithoutAPath() {
        assertThat(MailSettings.siteUrl("HTTPS://board.example.test:8443//")).isEqualTo("https://board.example.test:8443");
        assertThat(MailSettings.siteUrl("http://127.0.0.1:8080")).isEqualTo("http://127.0.0.1:8080");
        for (var bad : new String[]{"board.example.test", "ftp://board.example.test", "https://board.example.test/forum",
                "https://user@board.example.test", "https://board.example.test?x=1", "javascript:alert(1)"}) {
            assertThat(MailSettings.siteUrl(bad)).as(bad).isNull();
        }
    }
}
