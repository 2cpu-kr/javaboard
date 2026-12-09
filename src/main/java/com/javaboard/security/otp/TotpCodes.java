package com.javaboard.security.otp;

import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.HashingAlgorithm;
import dev.samstevens.totp.exceptions.CodeGenerationException;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.util.Utils;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.OptionalLong;
import java.util.regex.Pattern;

/**
 * Time-based one-time codes (TOTP, RFC 6238: SHA-1, 6 digits, 30 seconds), the kind every authenticator app (the
 * iPhone Passwords app, Google Authenticator, …) shows. A code is accepted one step before or after the current one
 * for clock drift; the caller remembers the step it matched so that the code is not accepted again.
 */
@Component
public class TotpCodes {

    public static final int PERIOD_SECONDS = 30;
    public static final int DIGITS = 6;
    private static final Pattern CODE = Pattern.compile("\\d{" + DIGITS + "}");

    private final DefaultSecretGenerator secrets = new DefaultSecretGenerator();
    private final DefaultCodeGenerator codes = new DefaultCodeGenerator(HashingAlgorithm.SHA1, DIGITS);

    /** A new random secret (32 Base32 characters, 160 bits). */
    public String newSecret() {
        return secrets.generate();
    }

    public static long step(Instant time) {
        return time.getEpochSecond() / PERIOD_SECONDS;
    }

    /** Whether {@code typed} looks like a code (six digits, spaces ignored). */
    public static boolean looksLikeCode(String typed) {
        return typed != null && CODE.matcher(typed.replace(" ", "")).matches();
    }

    /** The step {@code typed} is the code of, within one step of {@code now}; empty when it matches none. */
    public OptionalLong matchingStep(String secret, String typed, Instant now) {
        if (!looksLikeCode(typed)) {
            return OptionalLong.empty();
        }
        var given = typed.replace(" ", "").getBytes(StandardCharsets.US_ASCII);
        long current = step(now);
        for (long candidate = current - 1; candidate <= current + 1; candidate++) {
            if (MessageDigest.isEqual(code(secret, candidate).getBytes(StandardCharsets.US_ASCII), given)) {
                return OptionalLong.of(candidate);
            }
        }
        return OptionalLong.empty();
    }

    /** The code of a step. */
    public String code(String secret, long step) {
        try {
            return codes.generate(secret, step);
        } catch (CodeGenerationException e) {
            throw new IllegalStateException("Could not compute the OTP code", e);
        }
    }

    /** The QR code an authenticator app scans, as a {@code data:} image (allowed by the page's img-src). */
    public String qrImage(String issuer, String account, String secret) {
        var data = new QrData.Builder().label(account).secret(secret).issuer(issuer)
                .algorithm(HashingAlgorithm.SHA1).digits(DIGITS).period(PERIOD_SECONDS).build();
        var generator = new ZxingPngQrGenerator();
        try {
            return Utils.getDataUriForImage(generator.generate(data), generator.getImageMimeType());
        } catch (QrGenerationException e) {
            throw new IllegalStateException("Could not draw the OTP QR code", e);
        }
    }
}
