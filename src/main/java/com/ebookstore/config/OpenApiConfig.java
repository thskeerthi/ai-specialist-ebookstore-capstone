package com.ebookstore.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI 3 configuration.
 *
 * <p>Registers a Bearer JWT security scheme so the Swagger UI "Authorize" button
 * allows testers to supply an access token and test protected endpoints directly.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI-Powered E-Bookstore API")
                        .version("1.0.0")
                        .description("RESTful API for the AI-Powered E-Bookstore capstone project. " +
                                "Authenticate via POST /api/auth/login to obtain a Bearer token.")
                        .contact(new Contact()
                                .name("Capstone Project")
                                .email("admin@ebookstore.com")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME,
                                new SecurityScheme()
                                        .name(BEARER_SCHEME)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Paste the access token returned by POST /api/auth/login")));
    }
}
