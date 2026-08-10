package com.example.insurance.evrisk.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    static final String BEARER_SCHEME = "oauth2-jwt";

    @Bean
    public OpenAPI evRiskOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("EV Risk Model Aggregation API (stub)")
                        .version("v1")
                        .description("""
                                Framework stub for ingesting electric vehicle risk model signals from external
                                (vendor) and internal (carrier) models and aggregating them into a single
                                assessment. Concrete model adapters and aggregation strategies are intentionally
                                abstract; endpoints return HTTP 501 where behaviour is still to be implemented.

                                Data handling: callers must submit pseudonymized identifiers only. Raw VINs,
                                policy numbers and any direct policyholder identifiers are rejected by request
                                validation.""")
                        .contact(new Contact().name("EV Risk Platform").email("ev-risk@example-insurance.com"))
                        .license(new License().name("Proprietary")))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("OAuth2 client credentials access token issued by the carrier IdP")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
