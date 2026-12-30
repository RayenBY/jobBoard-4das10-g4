package tn.esprit.mlclustering.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tn.esprit.mlclustering.entity.AlgorithmType;

import java.util.List;
import java.util.Map;

@Schema(description = "Request to generate groups")
public record RunRequest(

        @Schema(description = "Course of MS3", example = "12")
        @NotNull @Positive Long courseId,

        @Schema(description = "Profiles of MS2", example = "[1, 2, 3, 4, 5, 6]")
        @NotEmpty @Size(max = 500) List<@NotNull @Positive Long> studentIds,

        @Schema(example = "2")
        @NotNull @Positive Integer groupCount,

        @Schema(description = "Weight of each criterion, total 1: academicLevel, skills, learningStyle, weeklyHours, interests",
                example = "{\"academicLevel\": 0.4, \"skills\": 0.4, \"learningStyle\": 0.2}")
        @NotEmpty Map<String, @NotNull @PositiveOrZero Double> criteria,

        @Schema(description = "Number of typical profiles. Empty: the engine chooses it", example = "2", nullable = true)
        @Min(2) Integer k,

        @Schema(description = "Empty: KMEANS", example = "KMEANS", nullable = true)
        AlgorithmType algorithm
) {
}
