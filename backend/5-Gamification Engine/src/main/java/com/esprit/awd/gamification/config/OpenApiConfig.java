package com.esprit.awd.gamification.config;

import com.esprit.awd.gamification.controller.HelloController;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation Swagger : declare le jeton "bearer" (bouton Authorize) et les codes 401/403 de toute l'API. */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "MS5 - Gamification Engine", version = "1.0.0",
                description = "Points, niveaux, badges, avatars et equipes. Authentification : jeton JWT Keycloak (realm jobboard)."),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Jeton d'acces Keycloak (champ access_token de la reponse /protocol/openid-connect/token)")
public class OpenApiConfig {

    /** Ajoute 401 et 403 a chaque operation protegee (sauf /hello, qui est public). */
    @Bean
    public OperationCustomizer authResponsesCustomizer() {
        return (operation, handlerMethod) -> {
            if (handlerMethod.getBeanType() != HelloController.class) {
                addAuthResponses(operation);
            }
            return operation;
        };
    }

    /** Ajoute les reponses 401 (jeton absent ou invalide) et 403 (role insuffisant) si elles n'existent pas deja. */
    public static void addAuthResponses(Operation operation) {
        if (operation.getResponses() == null) {
            operation.setResponses(new ApiResponses());
        }
        ApiResponses responses = operation.getResponses();
        if (!responses.containsKey("401")) {
            responses.addApiResponse("401",
                    new ApiResponse().description("Non authentifie : jeton absent, invalide ou expire"));
        }
        if (!responses.containsKey("403")) {
            responses.addApiResponse("403",
                    new ApiResponse().description("Acces refuse : le role du jeton ne permet pas cette operation"));
        }
    }
}
