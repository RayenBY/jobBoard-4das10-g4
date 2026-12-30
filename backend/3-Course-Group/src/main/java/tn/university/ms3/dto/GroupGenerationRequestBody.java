package tn.university.ms3.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.Map;
import tn.university.ms3.entity.ClusteringAlgorithm;

@Schema(description = "Parameters supplied by a tutor for ML group generation.")
public record GroupGenerationRequestBody(
        @Schema(description = "Number of groups to generate.", example = "2")
        @NotNull @Positive Integer groupCount,

        @Schema(description = "Weights for academicLevel, skills, learningStyle, weeklyHours and interests; total must be 1.",
                example = "{\"academicLevel\":0.4,\"skills\":0.4,\"learningStyle\":0.2}")
        @NotEmpty Map<String, @NotNull @PositiveOrZero Double> criteria,

        @Schema(description = "Optional number of typical profiles.", example = "2", nullable = true)
        @Min(2) Integer k,

        @Schema(description = "Optional clustering algorithm.", example = "KMEANS", nullable = true)
        ClusteringAlgorithm algorithm) {
}
