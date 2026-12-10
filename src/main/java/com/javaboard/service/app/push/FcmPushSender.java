package com.javaboard.service.app.push;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Firebase Cloud Messaging (HTTP v1 API) with a service account key file from the Firebase console: signs a short
 * JWT with the account's key, trades it for an access token (kept until shortly before it runs out) and sends each
 * message to {@code /v1/projects/<project>/messages:send}. The key file stays on the server
 * ({@code JAVABOARD_FCM_CREDENTIALS_FILE}); its contents are never logged.
 */
public class FcmPushSender implements AppPushSender {

    static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";
    private static final Logger log = LoggerFactory.getLogger(FcmPushSender.class);

    private final JsonMapper json = JsonMapper.builder().build();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String projectId;
    private final String clientEmail;
    private final PrivateKey key;
    private final URI tokenUri;
    private final URI sendUri;
    private final Clock clock;
    private String accessToken;
    private Instant accessTokenUntil = Instant.EPOCH;

    /** {@code apiBase} is {@code https://fcm.googleapis.com} (another address only in tests). */
    public FcmPushSender(Path credentialsFile, String apiBase, Clock clock) throws IOException, GeneralSecurityException {
        var credentials = json.readTree(Files.readString(credentialsFile));
        this.projectId = text(credentials, "project_id");
        this.clientEmail = text(credentials, "client_email");
        this.key = privateKey(text(credentials, "private_key"));
        this.tokenUri = URI.create(credentials.path("token_uri").asString("https://oauth2.googleapis.com/token"));
        this.sendUri = URI.create(apiBase + "/v1/projects/" + URLEncoder.encode(projectId, StandardCharsets.UTF_8)
                + "/messages:send");
        this.clock = clock;
    }

    @Override
    public boolean configured() {
        return true;
    }

    @Override
    public Result send(String token, String title, String text, Map<String, String> data) {
        try {
            var message = json.createObjectNode();
            var body = message.putObject("message");
            body.put("token", token);
            body.putObject("notification").put("title", title).put("body", text);
            var fields = body.putObject("data");
            data.forEach((name, value) -> {
                if (value != null) {
                    fields.put(name, value);
                }
            });
            var response = client.send(HttpRequest.newBuilder(sendUri).timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + accessToken())
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(message))).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return Result.SENT;
            }
            if (response.statusCode() == 404 || response.body().contains("UNREGISTERED")) {
                return Result.GONE;
            }
            if (response.statusCode() == 401) {
                synchronized (this) {
                    accessTokenUntil = Instant.EPOCH;
                }
            }
            log.warn("FCM refused a push message: HTTP {}", response.statusCode());
            return Result.FAILED;
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            log.warn("Could not send a push message: {}", e.toString());
            return Result.FAILED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.FAILED;
        }
    }

    /** A current access token, fetched again five minutes before the last one runs out. */
    synchronized String accessToken() throws IOException, InterruptedException, GeneralSecurityException {
        var now = clock.instant();
        if (accessToken != null && now.isBefore(accessTokenUntil)) {
            return accessToken;
        }
        var form = "grant_type=" + URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", StandardCharsets.UTF_8)
                + "&assertion=" + jwt(now);
        var response = client.send(HttpRequest.newBuilder(tokenUri).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("the token endpoint answered HTTP " + response.statusCode());
        }
        var answer = json.readTree(response.body());
        accessToken = text(answer, "access_token");
        accessTokenUntil = now.plusSeconds(Math.max(60, answer.path("expires_in").asLong(3600) - 300));
        return accessToken;
    }

    private String jwt(Instant now) throws GeneralSecurityException {
        var encoder = Base64.getUrlEncoder().withoutPadding();
        var claims = new LinkedHashMap<String, Object>();
        claims.put("iss", clientEmail);
        claims.put("scope", SCOPE);
        claims.put("aud", tokenUri.toString());
        claims.put("iat", now.getEpochSecond());
        claims.put("exp", now.getEpochSecond() + 3600);
        var unsigned = encoder.encodeToString("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8))
                + "." + encoder.encodeToString(json.writeValueAsBytes(claims));
        var signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update(unsigned.getBytes(StandardCharsets.US_ASCII));
        return unsigned + "." + encoder.encodeToString(signature.sign());
    }

    private static PrivateKey privateKey(String pem) throws GeneralSecurityException {
        var base64 = pem.replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
    }

    private static String text(JsonNode node, String field) {
        var value = node.path(field).asString("");
        if (value.isBlank()) {
            throw new IllegalArgumentException("the FCM credentials have no " + field);
        }
        return value;
    }
}
