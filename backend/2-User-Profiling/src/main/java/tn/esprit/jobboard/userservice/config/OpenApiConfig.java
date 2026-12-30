package tn.esprit.jobboard.userservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Adds the "Authorize" button to Swagger: paste a Keycloak token there. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi(@Value("${keycloak.token-url}") String tokenUrl) {
        return new OpenAPI()
                .info(new Info().title("User / Profiling (MS2)").version("1.0.0"))
                .components(new Components().addSecuritySchemes("bearer", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("access_token given by Keycloak: " + tokenUrl)))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
