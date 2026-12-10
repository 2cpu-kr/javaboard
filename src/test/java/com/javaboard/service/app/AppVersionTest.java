package com.javaboard.service.app;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AppVersionTest {

    private static AppVersion version(String text) {
        return AppVersion.parse(text).orElseThrow();
    }

    @Test
    void versionsAreComparedNumberByNumber() {
        assertThat(version("1.9.0").olderThan(version("1.10.0"))).isTrue();
        assertThat(version("1.2").compareTo(version("1.2.0"))).isZero();
        assertThat(version("1.2")).isEqualTo(version("1.2.0")).hasSameHashCodeAs(version("1.2.0"));
        assertThat(version("2.0.0+15").olderThan(version("2.0.1"))).isTrue();
        assertThat(version("1.0.0-beta")).hasToString("1.0.0");
    }

    @Test
    void textThatIsNoVersionIsRefused() {
        assertThat(AppVersion.parse("abc")).isEmpty();
        assertThat(AppVersion.parse("1..2")).isEmpty();
        assertThat(AppVersion.parse(null)).isEmpty();
        assertThat(AppVersion.normalizeSetting(" ")).contains("");
        assertThat(AppVersion.normalizeSetting(" 1.02.3 ")).contains("1.2.3");
        assertThat(AppVersion.normalizeSetting("v1")).isEmpty();
    }

    @Test
    void anUnknownVersionIsNeverOlder() {
        assertThat(AppVersion.olderThan(Optional.empty(), AppVersion.parse("9.0"))).isFalse();
        assertThat(AppVersion.olderThan(AppVersion.parse("1.0"), Optional.empty())).isFalse();
        assertThat(AppVersion.olderThan(AppVersion.parse("1.0"), AppVersion.parse("1.0.1"))).isTrue();
    }
}
