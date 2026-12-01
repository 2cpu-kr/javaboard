package com.javaboard.config;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:swagger-test",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class SwaggerConfigTest {

    @LocalServerPort
    private int port;

    @Test
    void servesSwaggerUiAndSiteSettingSchemaWithoutLogin() throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            var redirect = get(client, "/swagger-ui.html");
            assertThat(redirect.statusCode()).isEqualTo(302);
            assertThat(redirect.headers().firstValue("location")).contains("/swagger-ui/index.html");

            var ui = get(client, "/swagger-ui/index.html");
            assertThat(ui.statusCode()).isEqualTo(200);
            assertThat(ui.body()).contains("Swagger UI");
            assertThat(get(client, "/swagger-ui/swagger-initializer.js").statusCode()).isEqualTo(200);

            var uiConfig = get(client, "/v3/api-docs/swagger-config");
            assertThat(uiConfig.statusCode()).isEqualTo(200);
            assertThat(JsonPath.parse(uiConfig.body()).read("$.url", String.class)).isEqualTo("/v3/api-docs");

            var docs = get(client, "/v3/api-docs");
            assertThat(docs.statusCode()).isEqualTo(200);
            var document = JsonPath.parse(docs.body());
            assertThat(document.read("$.info.title", String.class)).isEqualTo("Javaboard API");
            Map<String, Object> properties = document.read("$.components.schemas.SiteSetting.properties");
            assertThat(properties)
                    .containsKeys("settingKey", "settingValue", "valueType", "description", "updatedAt");

            assertThat(get(client, "/").statusCode()).isEqualTo(401);
        }
    }

    private HttpResponse<String> get(HttpClient client, String path) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
