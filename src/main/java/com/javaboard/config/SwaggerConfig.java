package com.javaboard.config;

import com.javaboard.domain.settings.SiteSetting;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocAnnotationsUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SwaggerConfig {

    @Bean
    OpenAPI javaboardOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Javaboard API")
                .description("커뮤니티 게시판 API")
                .version("v1"));
    }

    @Bean
    OpenApiCustomizer siteSettingSchema() {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            Components components = openApi.getComponents();
            // Register after schema pruning so it appears before there is a settings endpoint.
            SpringDocAnnotationsUtils.extractSchema(components, SiteSetting.class, null, null,
                    openApi.getSpecVersion());
            components.getSchemas().get("SiteSetting").setDescription("사이트 설정의 키, 값, 값 유형 및 수정 시각");
        };
    }
}
