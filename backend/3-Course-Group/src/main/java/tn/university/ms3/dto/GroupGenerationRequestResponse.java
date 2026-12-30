package tn.university.ms3.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Accepted group generation request and its MS4 run identifier.")
public record GroupGenerationRequestResponse(
        Long requestId,
        Long courseId,
        String runId,
        String status) {
}
