package com.javaboard.security.social;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

/**
 * Apple's client secret: a JWT signed (ES256) with the app's Sign in with Apple key, issued by the team for the
 * Services ID. Apple accepts one for up to six months; this one lasts a day and is made again an hour before it ends.
 * The key is read from its file when a secret is made and never logged.
 */
final class AppleClientSecret {

    private static final Duration LIFETIME = Duration.ofDays(1);
    private static final Duration RENEW_BEFORE = Duration.ofHours(1);

    private final SocialProperties.Provider settings;
    private final String audience;
    private String secret;
    private Instant expiresAt = Instant.EPOCH;

    AppleClientSecret(SocialProperties.Provider settings, String defaultAudience) {
        this.settings = settings;
        // Tests point the provider at a fake issuer, which is then also the audience.
        this.audience = StringUtils.hasText(settings.issuerUri()) ? settings.issuerUri() : defaultAudience;
    }

    synchronized String current() {
        var now = Instant.now();
        if (secret == null || now.isAfter(expiresAt.minus(RENEW_BEFORE))) {
            expiresAt = now.plus(LIFETIME);
            secret = sign(now, expiresAt);
        }
        return secret;
    }

    private String sign(Instant issuedAt, Instant expires) {
        var claims = new JWTClaimsSet.Builder()
                .issuer(settings.teamId())
                .subject(settings.clientId())
                .audience(audience)
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(expires))
                .build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.ES256).keyID(settings.keyId()).build(), claims);
        try {
            jwt.sign(new ECDSASigner(privateKey()));
        } catch (JOSEException e) {
            throw new IllegalStateException("Could not sign the Apple client secret", e);
        }
        return jwt.serialize();
    }

    private ECPrivateKey privateKey() {
        try {
            var pem = Files.readString(Path.of(settings.privateKeyPath()), StandardCharsets.US_ASCII);
            var base64 = pem.replaceAll("-----(BEGIN|END) PRIVATE KEY-----", "").replaceAll("\\s", "");
            var spec = new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64));
            return (ECPrivateKey) KeyFactory.getInstance("EC").generatePrivate(spec);
        } catch (IOException | GeneralSecurityException | IllegalArgumentException | ClassCastException e) {
            // The message names the setting, never the key.
            throw new IllegalStateException("JAVABOARD_OAUTH_APPLE_PRIVATE_KEY_PATH does not hold a readable EC private key (.p8)");
        }
    }
}
