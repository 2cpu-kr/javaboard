package com.javaboard.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSAVerifier;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.springframework.test.context.DynamicPropertyRegistry;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A stand-in for the four SNS providers in tests, on a local port: authorization, token, user info and key set
 * endpoints at {@code /<provider>/...}, answering in each provider's own format (Naver's {@code response} wrapper,
 * Kakao's {@code kakao_account}, ID tokens for Google and Apple signed with a test RSA key). The token endpoint checks
 * the client credentials, and for Apple verifies the ES256 client secret JWT against the test key it handed out.
 * Tests say who signs in next with {@link #nextUser}; {@link #register} points the app's settings here. One server
 * serves the whole test run ({@link #shared}); tests use distinct provider user ids.
 */
public final class FakeSocialServer {

    public static final List<String> PROVIDERS = List.of("naver", "kakao", "google", "apple");
    public static final String CLIENT_SECRET = "test-client-secret";
    private static final String APPLE_TEAM = "TEAMID1234";
    private static final String APPLE_KEY_ID = "KEYID12345";
    private static final ObjectMapper JSON = new ObjectMapper();

    /** Who signs in at a provider; {@code null} values are left out of the provider's answer. */
    public record User(String id, String email, String nickname) {
    }

    private record Grant(String provider, String nonce, User user) {
    }

    private final HttpServer server;
    private final RSAKey idTokenKey;
    private final ECKey appleKey;
    private final Path appleKeyFile;
    private final Map<String, User> nextUsers = new ConcurrentHashMap<>();
    private final Map<String, String> nextErrors = new ConcurrentHashMap<>();
    private final Map<String, Grant> codes = new ConcurrentHashMap<>();
    private final Map<String, Grant> accessTokens = new ConcurrentHashMap<>();
    private final Map<String, Map<String, String>> lastAuthorizations = new ConcurrentHashMap<>();
    private volatile boolean appleSecretVerified;

    private static FakeSocialServer shared;

    /** The server of this test run, started on first use; it stops with the test JVM. */
    public static synchronized FakeSocialServer shared() {
        if (shared == null) {
            shared = new FakeSocialServer();
        }
        return shared;
    }

    private FakeSocialServer() {
        try {
            idTokenKey = new RSAKeyGenerator(2048).keyID("test-rsa").generate();
            appleKey = new ECKeyGenerator(Curve.P_256).keyID(APPLE_KEY_ID).generate();
            appleKeyFile = Files.createTempFile("apple-test-key", ".p8");
            appleKeyFile.toFile().deleteOnExit();
            var pkcs8 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                    .encodeToString(appleKey.toECPrivateKey().getEncoded());
            Files.writeString(appleKeyFile, "-----BEGIN PRIVATE KEY-----\n" + pkcs8 + "\n-----END PRIVATE KEY-----\n");
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/", this::handle);
        // Daemon threads, so the server never keeps the test JVM alive.
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool(runnable -> {
            var thread = new Thread(runnable, "fake-social-server");
            thread.setDaemon(true);
            return thread;
        }));
        server.start();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** The app settings that point every provider at this server. */
    public void register(DynamicPropertyRegistry registry) {
        for (var provider : PROVIDERS) {
            var prefix = "javaboard.oauth." + provider + ".";
            var base = baseUrl() + "/" + provider;
            registry.add(prefix + "client-id", () -> provider + "-client");
            registry.add(prefix + "authorization-uri", () -> base + "/authorize");
            registry.add(prefix + "token-uri", () -> base + "/token");
            if (provider.equals("apple")) {
                registry.add(prefix + "team-id", () -> APPLE_TEAM);
                registry.add(prefix + "key-id", () -> APPLE_KEY_ID);
                registry.add(prefix + "private-key-path", appleKeyFile::toString);
            } else {
                registry.add(prefix + "client-secret", () -> CLIENT_SECRET);
                registry.add(prefix + "user-info-uri", () -> base + "/userinfo");
            }
            if (provider.equals("google") || provider.equals("apple")) {
                registry.add(prefix + "jwk-set-uri", () -> base + "/jwks");
                registry.add(prefix + "issuer-uri", () -> base);
            }
        }
    }

    public void nextUser(String provider, User user) {
        nextErrors.remove(provider);
        nextUsers.put(provider, user);
    }

    /** The next sign-in at the provider ends with this OAuth error (e.g. access_denied when the user cancels). */
    public void nextError(String provider, String error) {
        nextErrors.put(provider, error);
    }

    /** The query parameters of the provider's last authorization request. */
    public Map<String, String> lastAuthorization(String provider) {
        return lastAuthorizations.getOrDefault(provider, Map.of());
    }

    /** Whether Apple's token endpoint received a client secret signed with the test key, with the right claims. */
    public boolean appleSecretVerified() {
        return appleSecretVerified;
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            var parts = exchange.getRequestURI().getPath().split("/");
            if (parts.length != 3) {
                send(exchange, 404, "text/plain", "not found");
                return;
            }
            var provider = parts[1];
            switch (parts[2]) {
                case "authorize" -> authorize(exchange, provider);
                case "token" -> token(exchange, provider);
                case "userinfo" -> userInfo(exchange, provider);
                case "jwks" -> send(exchange, 200, "application/json", new JWKSet(idTokenKey.toPublicJWK()).toString());
                default -> send(exchange, 404, "text/plain", "not found");
            }
        } catch (Exception e) {
            send(exchange, 500, "text/plain", e.toString());
        }
    }

    /**
     * Answers like the provider after the person agreed: a redirect back with a code, or (Apple, form_post) the
     * fields the provider's page would post back, as JSON for the test to post itself.
     */
    private void authorize(HttpExchange exchange, String provider) throws IOException {
        var query = parse(exchange.getRequestURI().getRawQuery());
        lastAuthorizations.put(provider, query);
        var answer = new LinkedHashMap<String, String>();
        var error = nextErrors.remove(provider);
        if (error != null) {
            answer.put("error", error);
        } else {
            var code = UUID.randomUUID().toString();
            codes.put(code, new Grant(provider, query.get("nonce"), nextUsers.get(provider)));
            answer.put("code", code);
        }
        answer.put("state", query.get("state"));
        if ("form_post".equals(query.get("response_mode"))) {
            answer.put("redirect_uri", query.get("redirect_uri"));
            send(exchange, 200, "application/json", JSON.writeValueAsString(answer));
            return;
        }
        var location = new StringBuilder(query.get("redirect_uri"));
        char separator = '?';
        for (var entry : answer.entrySet()) {
            location.append(separator).append(entry.getKey()).append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            separator = '&';
        }
        exchange.getResponseHeaders().add("Location", location.toString());
        exchange.sendResponseHeaders(302, -1);
    }

    private void token(HttpExchange exchange, String provider) throws Exception {
        var form = parse(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        var grant = codes.remove(form.getOrDefault("code", ""));
        if (grant == null || !grant.provider().equals(provider) || !(provider + "-client").equals(form.get("client_id"))
                || !validSecret(provider, form.get("client_secret"))) {
            send(exchange, 400, "application/json", "{\"error\":\"invalid_grant\"}");
            return;
        }
        var accessToken = UUID.randomUUID().toString();
        accessTokens.put(accessToken, grant);
        var answer = new LinkedHashMap<String, Object>();
        answer.put("access_token", accessToken);
        answer.put("token_type", "Bearer");
        answer.put("expires_in", 3600);
        if (provider.equals("google") || provider.equals("apple")) {
            answer.put("id_token", idToken(provider, grant));
        }
        send(exchange, 200, "application/json", JSON.writeValueAsString(answer));
    }

    private boolean validSecret(String provider, String secret) throws Exception {
        if (!provider.equals("apple")) {
            return CLIENT_SECRET.equals(secret);
        }
        var jwt = SignedJWT.parse(secret);
        var claims = jwt.getJWTClaimsSet();
        boolean valid = jwt.getHeader().getAlgorithm().equals(JWSAlgorithm.ES256)
                && APPLE_KEY_ID.equals(jwt.getHeader().getKeyID())
                && jwt.verify(new ECDSAVerifier(appleKey.toECPublicKey()))
                && APPLE_TEAM.equals(claims.getIssuer())
                && "apple-client".equals(claims.getSubject())
                && claims.getAudience().contains(baseUrl() + "/apple")
                && claims.getExpirationTime().toInstant().isAfter(Instant.now());
        appleSecretVerified |= valid;
        return valid;
    }

    private String idToken(String provider, Grant grant) throws Exception {
        var user = grant.user();
        var now = Instant.now();
        var claims = new JWTClaimsSet.Builder()
                .issuer(baseUrl() + "/" + provider)
                .subject(user.id())
                .audience(provider + "-client")
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(600)))
                .claim("nonce", grant.nonce());
        if (user.email() != null) {
            claims.claim("email", user.email()).claim("email_verified", provider.equals("apple") ? "true" : true);
        }
        if (user.nickname() != null && provider.equals("google")) {
            claims.claim("name", user.nickname());
        }
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(idTokenKey.getKeyID()).build(), claims.build());
        jwt.sign(new RSASSASigner(idTokenKey));
        return jwt.serialize();
    }

    private void userInfo(HttpExchange exchange, String provider) throws IOException {
        var authorization = exchange.getRequestHeaders().getFirst("Authorization");
        var grant = authorization == null ? null : accessTokens.get(authorization.replaceFirst("^Bearer ", ""));
        if (grant == null) {
            send(exchange, 401, "application/json", "{\"error\":\"invalid_token\"}");
            return;
        }
        var user = grant.user();
        Map<String, Object> answer = switch (provider) {
            case "naver" -> {
                var response = withoutNulls("id", user.id(), "email", user.email(), "nickname", user.nickname());
                yield Map.of("resultcode", "00", "message", "success", "response", response);
            }
            case "kakao" -> {
                var account = new LinkedHashMap<String, Object>(withoutNulls("email", user.email()));
                if (user.nickname() != null) {
                    account.put("profile", Map.of("nickname", user.nickname()));
                }
                yield Map.of("id", Long.parseLong(user.id()), "kakao_account", account);
            }
            default -> withoutNulls("sub", user.id(), "email", user.email(), "name", user.nickname());
        };
        send(exchange, 200, "application/json", JSON.writeValueAsString(answer));
    }

    private static Map<String, Object> withoutNulls(String... namesAndValues) {
        var map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            if (namesAndValues[i + 1] != null) {
                map.put(namesAndValues[i], namesAndValues[i + 1]);
            }
        }
        return map;
    }

    private static Map<String, String> parse(String encoded) {
        var values = new LinkedHashMap<String, String>();
        if (encoded == null || encoded.isEmpty()) {
            return values;
        }
        for (var pair : encoded.split("&")) {
            var at = pair.indexOf('=');
            var name = URLDecoder.decode(at < 0 ? pair : pair.substring(0, at), StandardCharsets.UTF_8);
            values.put(name, at < 0 ? "" : URLDecoder.decode(pair.substring(at + 1), StandardCharsets.UTF_8));
        }
        return values;
    }

    private static void send(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        var bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
