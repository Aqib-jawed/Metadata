package com.autorabit.metatrack.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the Springdoc OpenAPI 2.x documentation with JWT bearer security scheme.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    /**
     * Builds the {@link OpenAPI} descriptor with project metadata and a globally
     * applicable JWT bearer security scheme.
     *
     * @return the configured {@link OpenAPI} instance
     */
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Metadata Change Tracker API")
                        .description("""
                            A production-grade mini version-control system for structured JSON metadata.
                            Think of it as "Git for JSON configs" — any Salesforce metadata artifact
                            (field definitions, workflow rules, page layouts) can be versioned, diffed,
                            and rolled back through this clean REST API.
                            """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("AutoRABIT DevSecOps")
                                .email("engineering@autorabit.com"))
                        .license(new License().name("MIT")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the JWT obtained from POST /api/auth/login")));
    }
}
