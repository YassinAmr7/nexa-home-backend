package com.nexahome.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {
    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI nexaHomeOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Nexa Home API")
                        .version("v1")
                        .description("Smart Home Automation & Energy Management backend. "
                                + "Seed users: omar@nexa.home / mona@nexa.home / cleaner@nexa.home, password: password123"))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
