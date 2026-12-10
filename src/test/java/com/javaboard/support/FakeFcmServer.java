package com.javaboard.support;

import com.sun.net.httpserver.HttpServer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.Signature;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Stands in for Google's token endpoint and Firebase Cloud Messaging (HTTP v1) on 127.0.0.1: checks the signed JWT
 * with the key of the service account file it wrote (a key made for the test, never a real one), answers with an
 * access token, and keeps the messages it was sent. Tokens in {@link #gone} answer 404 UNREGISTERED.
 */
public final class FakeFcmServer {

    public static final String PROJECT = "javaboard-test";
    private static final String ACCESS_TOKEN = "fake-access-token";

    private final JsonMapper json = JsonMapper.builder().build();
    private final HttpServer server;
    private final KeyPair keys;
    private final Path credentials;
    public final List<JsonNode> messages = new CopyOnWriteArrayList<>();
    public final List<String> assertions = new CopyOnWriteArrayList<>();
    public final Set<String> gone = ConcurrentHashMap.newKeySet();

    public FakeFcmServer() {
        try {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            keys = generator.generateKeyPair();
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/token", exchange -> {
                var form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                var assertion = URLDecoder.decode(form.substring(form.indexOf("assertion=") + 10), StandardCharsets.UTF_8);
                assertions.add(assertion);
                boolean ok = verifies(assertion);
                var body = ok ? "{\"access_token\":\"" + ACCESS_TOKEN + "\",\"expires_in\":3600}" : "{\"error\":\"invalid_grant\"}";
                send(exchange, ok ? 200 : 400, body);
            });
            server.createContext("/v1/projects/" + PROJECT + "/messages:send", exchange -> {
                if (!("Bearer " + ACCESS_TOKEN).equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                    send(exchange, 401, "{}");
                    return;
                }
                var message = json.readTree(exchange.getRequestBody().readAllBytes()).path("message");
                if (gone.contains(message.path("token").asString())) {
                    send(exchange, 404, "{\"error\":{\"status\":\"NOT_FOUND\",\"details\":[{\"errorCode\":\"UNREGISTERED\"}]}}");
                    return;
                }
                messages.add(message);
                send(exchange, 200, "{\"name\":\"projects/" + PROJECT + "/messages/1\"}");
            });
            server.start();
            credentials = Files.createTempFile("fcm-test", ".json");
            credentials.toFile().deleteOnExit();
            var pem = "-----BEGIN PRIVATE KEY-----\n"
                    + Base64.getMimeEncoder().encodeToString(keys.getPrivate().getEncoded()) + "\n-----END PRIVATE KEY-----\n";
            var file = json.createObjectNode().put("type", "service_account").put("project_id", PROJECT)
                    .put("client_email", "push@" + PROJECT + ".iam.gserviceaccount.com").put("private_key", pem)
                    .put("token_uri", baseUrl() + "/token");
            Files.writeString(credentials, json.writeValueAsString(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public Path credentials() {
        return credentials;
    }

    public void stop() {
        server.stop(0);
    }

    /** The JWT is signed with the service account's key and asks for the FCM scope. */
    private boolean verifies(String jwt) {
        try {
            var parts = jwt.split("\\.");
            var signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(keys.getPublic());
            signature.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            var claims = json.readTree(Base64.getUrlDecoder().decode(parts[1]));
            return signature.verify(Base64.getUrlDecoder().decode(parts[2]))
                    && claims.path("scope").asString().equals("https://www.googleapis.com/auth/firebase.messaging")
                    && claims.path("aud").asString().equals(baseUrl() + "/token");
        } catch (Exception e) {
            return false;
        }
    }

    private static void send(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        var bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
