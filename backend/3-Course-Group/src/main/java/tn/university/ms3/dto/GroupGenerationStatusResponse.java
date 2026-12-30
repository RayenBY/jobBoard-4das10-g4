package tn.university.ms3.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Schema(description = "MS4 run status associated with an MS3 generation request.")
public record GroupGenerationStatusResponse(
        Long requestId,
        Long courseId,
        String runId,
        String status,
        String algorithm,
        Integer k,
        int groupCount,
        Map<String, Double> criteria,
        List<String> features,
        Double silhouetteScore,
        String errorMessage,
        Instant startedAt,
        Instant finishedAt) {
}
