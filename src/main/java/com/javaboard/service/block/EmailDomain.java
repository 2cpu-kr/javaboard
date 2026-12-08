package com.javaboard.service.block;

import java.net.IDN;
import java.util.Iterator;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * An email domain as administrators block it and members' emails are checked: lower case ASCII (internationalized
 * names in punycode), labels of letters, digits and inner hyphens. A name without a dot is a top-level domain
 * ({@code xyz}: every {@code .xyz} address). What people type may start with {@code @}, {@code *.} or a dot.
 */
public record EmailDomain(String name) {

    public static final String INVALID = "도메인 형식이 올바르지 않습니다. 예: test.com";
    /** {@code block_value} holds at most this many characters. */
    static final int MAX_LENGTH = 100;

    private static final Pattern LABEL = Pattern.compile("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?");

    public static Optional<EmailDomain> parse(String input) {
        if (input == null) {
            return Optional.empty();
        }
        var value = input.strip().toLowerCase(Locale.ROOT);
        if (value.startsWith("@")) {
            value = value.substring(1);
        } else if (value.startsWith("*.")) {
            value = value.substring(2);
        } else if (value.startsWith(".")) {
            value = value.substring(1);
        }
        if (value.endsWith(".")) {
            value = value.substring(0, value.length() - 1);
        }
        try {
            value = IDN.toASCII(value, IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            return Optional.empty();
        }
        for (var label : value.split("\\.", -1)) {
            if (!LABEL.matcher(label).matches()) {
                return Optional.empty();
            }
        }
        return Optional.of(new EmailDomain(value));
    }

    /** The domain of an email address (after its last {@code @}); empty when it has none or it is not a host name. */
    public static Optional<EmailDomain> ofEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        var at = email.lastIndexOf('@');
        var host = email.substring(at + 1);
        return at < 0 || host.startsWith(".") || host.startsWith("@") ? Optional.empty() : parse(host);
    }

    /** This domain and every parent domain, from itself to its top-level domain ({@code a.test.com, test.com, com}). */
    public Iterable<String> withParents() {
        return () -> new Iterator<>() {
            private String next = name;

            @Override
            public boolean hasNext() {
                return next != null;
            }

            @Override
            public String next() {
                var current = next;
                var dot = current.indexOf('.');
                next = dot < 0 ? null : current.substring(dot + 1);
                return current;
            }
        };
    }

    /** The name as people read it (internationalized names out of punycode). */
    public String display() {
        return IDN.toUnicode(name);
    }

    @Override
    public String toString() {
        return name;
    }
}
