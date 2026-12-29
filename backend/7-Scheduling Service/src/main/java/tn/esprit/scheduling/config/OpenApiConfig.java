package tn.esprit.scheduling.config;

import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI schedulingOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Scheduling Service (MS7)").version("1.0")
                        .description("Sessions, rooms, availabilities, participants, reminders, deadlines"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"))
                        .addSchemas("Error", new ObjectSchema()
                                .addProperty("status", new IntegerSchema())
                                .addProperty("error", new StringSchema())))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    // Documents the error codes of every endpoint
    @Bean
    OperationCustomizer errorResponses() {
        return (operation, handler) -> {
            boolean get = handler.hasMethodAnnotation(GetMapping.class);
            boolean write = handler.hasMethodAnnotation(PostMapping.class)
                    || handler.hasMethodAnnotation(PutMapping.class);
            boolean byId = java.util.Arrays.stream(handler.getMethodParameters())
                    .anyMatch(p -> p.hasParameterAnnotation(PathVariable.class));

            add(operation, "401", "Missing or invalid token");
            if (!get) add(operation, "403", "Role not allowed");
            if (write) add(operation, "400", "Invalid data");
            if (byId || write) add(operation, "404", "Resource not found");
            if (!get) add(operation, "409", "Business rule conflict");
            if (write) add(operation, "503", "A remote service is unavailable");
            return operation;
        };
    }

    private void add(io.swagger.v3.oas.models.Operation operation, String code, String description) {
        operation.getResponses().addApiResponse(code, new ApiResponse().description(description)
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/Error")))));
    }
}
