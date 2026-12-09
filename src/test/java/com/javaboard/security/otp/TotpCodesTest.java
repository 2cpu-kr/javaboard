package com.javaboard.security.otp;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TotpCodesTest {

    /** RFC 6238 test secret "12345678901234567890" in Base32. */
    private static final String SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

    private final TotpCodes totp = new TotpCodes();

    @Test
    void codesFollowRfc6238AndAcceptOneStepOfDrift() {
        // RFC 6238 appendix B, SHA-1 at T = 59 s: 94287082, of which an app shows the last six digits.
        assertThat(totp.code(SECRET, TotpCodes.step(Instant.ofEpochSecond(59)))).isEqualTo("287082");

        var now = Instant.ofEpochSecond(1_111_111_109L);
        long step = TotpCodes.step(now);
        assertThat(totp.matchingStep(SECRET, totp.code(SECRET, step), now)).hasValue(step);
        assertThat(totp.matchingStep(SECRET, totp.code(SECRET, step - 1), now)).hasValue(step - 1);
        assertThat(totp.matchingStep(SECRET, totp.code(SECRET, step + 1), now)).hasValue(step + 1);
        assertThat(totp.matchingStep(SECRET, totp.code(SECRET, step + 2), now)).isEmpty();
        assertThat(totp.matchingStep(SECRET, "12345", now)).isEmpty();
        assertThat(totp.matchingStep(SECRET, null, now)).isEmpty();
    }

    @Test
    void recoveryCodesIgnoreCaseSpacesAndDashes() {
        var codes = RecoveryCodes.generate();
        assertThat(codes).hasSize(RecoveryCodes.COUNT).doesNotHaveDuplicates();
        var shown = RecoveryCodes.format(codes.getFirst());
        assertThat(shown).matches("[A-Z2-9]{5}-[A-Z2-9]{5}");
        assertThat(RecoveryCodes.normalize(" " + shown.toLowerCase() + " ")).hasValue(codes.getFirst());
        assertThat(RecoveryCodes.normalize("123456")).isEmpty();
        assertThat(RecoveryCodes.normalize("ABCDE-FGHI0")).isEmpty();
    }

    @Test
    void theQrCodeIsAPngDataImage() {
        assertThat(totp.qrImage("Javaboard", "otp-admin", totp.newSecret())).startsWith("data:image/png;base64,");
        assertThat(totp.newSecret()).matches("[A-Z2-7]{32}");
    }
}
