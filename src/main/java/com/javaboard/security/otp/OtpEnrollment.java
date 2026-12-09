package com.javaboard.security.otp;

import com.javaboard.repository.settings.SiteSettingRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Setting OTP up in two requests: the first makes a secret and shows it as a QR code (and as text to type), keeping it
 * encrypted in the session; the second saves it once the app's code matches ({@link OtpAccounts#enable}). The new
 * recovery codes then wait in the session for the one page that shows them ({@link #takeNewCodes}).
 */
@Component
public class OtpEnrollment {

    static final String ENROLLING_ATTRIBUTE = "javaboard.otp.ENROLLING";
    static final String NEW_CODES_ATTRIBUTE = "javaboard.otp.NEW_CODES";
    private static final String SITE_TITLE_KEY = "site.title";

    /** What the setup page shows: the QR code and the secret in groups of four letters. */
    public record View(String qrImage, String secret) {
    }

    private record Enrolling(long userId, String sealed) implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;
    }

    private final TotpCodes totp;
    private final OtpSecretCipher cipher;
    private final SiteSettingRepository settings;

    public OtpEnrollment(TotpCodes totp, OtpSecretCipher cipher, SiteSettingRepository settings) {
        this.totp = totp;
        this.cipher = cipher;
        this.settings = settings;
    }

    /** Whether OTP can be set up at all (the server has the key). */
    public boolean available() {
        return cipher.available();
    }

    /** The secret being set up for this user (kept across reloads of the page), shown to scan. */
    public View start(HttpServletRequest request, long userId, String account) {
        var secret = secret(request, userId).orElseGet(() -> {
            var created = totp.newSecret();
            request.getSession().setAttribute(ENROLLING_ATTRIBUTE, new Enrolling(userId, cipher.encrypt(userId, created)));
            return created;
        });
        return new View(totp.qrImage(issuer(), account, secret), String.join(" ", secret.split("(?<=\\G.{4})")));
    }

    /** The secret {@link #start} made for this user in this session. */
    public Optional<String> secret(HttpServletRequest request, long userId) {
        var session = request.getSession(false);
        if (session == null || !(session.getAttribute(ENROLLING_ATTRIBUTE) instanceof Enrolling enrolling)
                || enrolling.userId() != userId || !cipher.available()) {
            return Optional.empty();
        }
        return Optional.of(cipher.decrypt(userId, enrolling.sealed()));
    }

    /** Ends the setup and keeps the new recovery codes for the page that shows them. */
    public void finish(HttpServletRequest request, List<String> recoveryCodes) {
        var session = request.getSession();
        session.removeAttribute(ENROLLING_ATTRIBUTE);
        session.setAttribute(NEW_CODES_ATTRIBUTE, new ArrayList<>(recoveryCodes));
    }

    /** The recovery codes just made, once: they are removed from the session as they are read. */
    @SuppressWarnings("unchecked")
    public Optional<List<String>> takeNewCodes(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session == null || !(session.getAttribute(NEW_CODES_ATTRIBUTE) instanceof List<?> codes)) {
            return Optional.empty();
        }
        session.removeAttribute(NEW_CODES_ATTRIBUTE);
        return Optional.of((List<String>) codes);
    }

    private String issuer() {
        return settings.findById(SITE_TITLE_KEY).map(setting -> setting.getSettingValue())
                .filter(title -> title != null && !title.isBlank()).map(String::strip).orElse("Javaboard");
    }
}
