package com.esprit.awd.gamification;

import com.esprit.awd.gamification.config.OpenApiConfig;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lot 8B : les codes 401 et 403 sont documentes dans Swagger. */
class OpenApiConfigTests {

    @Test
    void ajoute401Et403QuandAbsents() {
        Operation operation = new Operation();

        OpenApiConfig.addAuthResponses(operation);

        assertTrue(operation.getResponses().containsKey("401"));
        assertTrue(operation.getResponses().containsKey("403"));
    }

    @Test
    void neRemplacePasLesReponsesExistantes() {
        Operation operation = new Operation();
        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", new ApiResponse().description("OK"));
        responses.addApiResponse("403", new ApiResponse().description("deja documente"));
        operation.setResponses(responses);

        OpenApiConfig.addAuthResponses(operation);

        assertEquals("OK", operation.getResponses().get("200").getDescription());
        assertEquals("deja documente", operation.getResponses().get("403").getDescription());
        assertTrue(operation.getResponses().containsKey("401"));
    }
}
