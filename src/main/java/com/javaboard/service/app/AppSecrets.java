package com.javaboard.service.app;

import com.javaboard.domain.common.Sha256;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * The random secrets the member app gets (sign-in tokens, SNS hand-over codes) and how they are kept: 256 random
 * bits as Base64URL text, stored only as their SHA-256.
 */
final class AppSecrets {

    private static final SecureRandom RANDOM = new SecureRandom();

    private AppSecrets() {
    }

    static String newSecret() {
        var bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String secret) {
        return Sha256.hex(secret == null ? "" : secret);
    }
}
