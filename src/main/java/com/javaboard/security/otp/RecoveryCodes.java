package com.javaboard.security.otp;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * One-time recovery codes for a lost phone: {@value #COUNT} codes of {@value #LENGTH} letters and digits without the
 * look-alikes (0/O, 1/I/L), shown as {@code ABCDE-FGH23}. Typed codes ignore case, spaces and dashes.
 */
public final class RecoveryCodes {

    public static final int COUNT = 10;
    static final int LENGTH = 10;
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private RecoveryCodes() {
    }

    /** New codes in their plain form (to hash and to show once). */
    static List<String> generate() {
        var codes = new ArrayList<String>(COUNT);
        for (int i = 0; i < COUNT; i++) {
            var code = new StringBuilder(LENGTH);
            for (int j = 0; j < LENGTH; j++) {
                code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            }
            codes.add(code.toString());
        }
        return codes;
    }

    /** How a code is shown: two groups of five. */
    static String format(String code) {
        return code.substring(0, LENGTH / 2) + "-" + code.substring(LENGTH / 2);
    }

    /** The plain form of a typed code, or empty when it cannot be one. */
    static Optional<String> normalize(String typed) {
        if (typed == null) {
            return Optional.empty();
        }
        var code = typed.replace("-", "").replaceAll("\\s", "").toUpperCase(Locale.ROOT);
        return code.length() == LENGTH && code.chars().allMatch(c -> ALPHABET.indexOf(c) >= 0)
                ? Optional.of(code) : Optional.empty();
    }
}
