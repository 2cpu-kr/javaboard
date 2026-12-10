package com.javaboard.domain.member;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * A member's public id ({@code users.public_id}): 16 random bytes as 22 URL-safe Base64 characters. Pages and the app
 * API name members by it (a member menu, sending a message, their posts), never by the username or the numeric id, and
 * it cannot be guessed or counted through.
 */
public final class MemberPublicId {

    public static final int LENGTH = 22;
    private static final Pattern FORM = Pattern.compile("[A-Za-z0-9_-]{" + LENGTH + "}");
    private static final SecureRandom RANDOM = new SecureRandom();

    private MemberPublicId() {
    }

    public static String generate() {
        var bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Whether the value has the form of a public id (checked before looking it up). */
    public static boolean wellFormed(String value) {
        return value != null && FORM.matcher(value).matches();
    }
}
