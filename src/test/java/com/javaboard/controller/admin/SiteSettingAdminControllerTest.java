package com.javaboard.controller.admin;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:admin-settings-test",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class SiteSettingAdminControllerTest {

    private static final String PATH = "/api/admin/settings";

    @LocalServerPort
    private int port;

    @Autowired
    private SiteSettingRepository repository;

    @Test
    void adminCanReadAllStoredSettingsAsJson() throws Exception {
        SiteSetting custom = repository.save(new SiteSetting("site.custom", "custom value", "STRING", "Custom setting"));

        var response = get(PATH, "test-admin");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(value ->
                assertThat(value).startsWith("application/json"));
        var json = JsonPath.parse(response.body());
        List<String> keys = json.read("$[*].settingKey");
        assertThat(keys).containsExactly("analytics.script", "point.enabled", "site.custom", "site.description", "site.title");
        Map<String, Object> item = json.read("$[2]");
        assertThat(item).containsOnlyKeys("settingKey", "settingValue", "valueType", "description", "updatedAt")
                .containsEntry("settingKey", "site.custom")
                .containsEntry("settingValue", "custom value")
                .containsEntry("valueType", "STRING")
                .containsEntry("description", "Custom setting");
        assertThat(Instant.parse((String) item.get("updatedAt"))).isEqualTo(
                repository.findById(custom.getSettingKey()).orElseThrow().getUpdatedAt());
    }

    @Test
    void regularUserIsForbidden() throws Exception {
        assertThat(get(PATH, "test-member").statusCode()).isEqualTo(403);
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        assertThat(get(PATH, null).statusCode()).isEqualTo(401);
    }

    @Test
    void openApiDocumentsTheResponseAndAuthentication() throws Exception {
        var response = get("/v3/api-docs", null);

        assertThat(response.statusCode()).isEqualTo(200);
        var json = JsonPath.parse(response.body());
        String operation = "$.paths['" + PATH + "'].get";
        assertThat(json.read(operation + ".tags[0]", String.class)).isEqualTo("Admin - Site Settings");
        assertThat(json.read(operation + ".responses['200'].content['application/json'].schema.items['$ref']", String.class))
                .isEqualTo("#/components/schemas/SiteSettingResponse");
        List<String> basicAuthScopes = json.read(operation + ".security[0].basicAuth");
        assertThat(basicAuthScopes).isEmpty();
        assertThat(json.read("$.components.securitySchemes.basicAuth.scheme", String.class)).isEqualTo("basic");
    }

    private HttpResponse<String> get(String path, String username) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10));
        if (username != null) {
            var token = Base64.getEncoder().encodeToString((username + ":test-password").getBytes(StandardCharsets.UTF_8));
            request.header("Authorization", "Basic " + token);
        }
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestUsers {

        @Bean
        UserDetailsService testUsers() {
            return new InMemoryUserDetailsManager(
                    User.withUsername("test-admin").password("{noop}test-password").roles("ADMIN").build(),
                    User.withUsername("test-member").password("{noop}test-password").roles("USER").build());
        }
    }
}
