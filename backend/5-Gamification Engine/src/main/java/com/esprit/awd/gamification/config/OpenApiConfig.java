package com.esprit.awd.gamification.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Documentation Swagger : declare le jeton "bearer" (bouton Authorize) pour toute l'API. */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "MS5 - Gamification Engine", version = "1.0.0",
                description = "Points, niveaux, badges, avatars et equipes. Authentification : jeton JWT Keycloak (realm jobboard)."),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Jeton d'acces Keycloak (champ access_token de la reponse /protocol/openid-connect/token)")
public class OpenApiConfig {
}
