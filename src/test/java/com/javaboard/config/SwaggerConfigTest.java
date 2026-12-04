package com.javaboard.config;

import com.javaboard.support.WebIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SwaggerConfigTest extends WebIntegrationTest {

    @Test
    void servesSwaggerUiAndSiteSettingSchemaWithoutLogin() throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            var redirect = getJson(client, "/swagger-ui.html");
            assertThat(redirect.statusCode()).isEqualTo(302);
            assertThat(redirect.headers().firstValue("location")).contains("/swagger-ui/index.html");

            var ui = getJson(client, "/swagger-ui/index.html");
            assertThat(ui.statusCode()).isEqualTo(200);
            assertThat(ui.body()).contains("Swagger UI");
            assertThat(getJson(client, "/swagger-ui/swagger-initializer.js").statusCode()).isEqualTo(200);

            var uiConfig = getJson(client, "/v3/api-docs/swagger-config");
            assertThat(uiConfig.statusCode()).isEqualTo(200);
            assertThat(JsonPath.parse(uiConfig.body()).read("$.url", String.class)).isEqualTo("/v3/api-docs");

            var docs = getJson(client, "/v3/api-docs");
            assertThat(docs.statusCode()).isEqualTo(200);
            var document = JsonPath.parse(docs.body());
            assertThat(document.read("$.info.title", String.class)).isEqualTo("Javaboard API");
            Map<String, Object> properties = document.read("$.components.schemas.SiteSetting.properties");
            assertThat(properties)
                    .containsKeys("settingKey", "settingValue", "valueType", "description", "updatedAt");

            assertThat(getJson(client, "/my/profile").statusCode()).isEqualTo(401);
        }
    }

}
