package com.javaboard;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JavaboardApplicationTest {

    private static final String KEY = "java.net.preferIPv4Stack";
    private String original;

    @BeforeEach
    void saveProperty() {
        original = System.getProperty(KEY);
    }

    @AfterEach
    void restoreProperty() {
        if (original == null) {
            System.clearProperty(KEY);
        } else {
            System.setProperty(KEY, original);
        }
    }

    @Test
    void startupSelectsTheIpv4StackByDefault() {
        System.clearProperty(KEY);
        JavaboardApplication.useIpv4Stack();
        assertThat(System.getProperty(KEY)).isEqualTo("true");
    }

    @Test
    void explicitCommandLineChoiceIsKept() {
        System.setProperty(KEY, "false");
        JavaboardApplication.useIpv4Stack();
        assertThat(System.getProperty(KEY)).isEqualTo("false");
    }
}
