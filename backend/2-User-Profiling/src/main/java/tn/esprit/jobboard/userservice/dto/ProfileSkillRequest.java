package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "A skill of the profile")
public record ProfileSkillRequest(

        @Schema(description = "Id of a skill of the catalogue", example = "1")
        @NotNull(message = "skillId is required")
        Long skillId,

        @Schema(description = "Level from 1 (beginner) to 5 (expert)", example = "4")
        @NotNull(message = "level is required")
        @Min(value = 1, message = "level must be between 1 and 5")
        @Max(value = 5, message = "level must be between 1 and 5")
        Integer level,

        @Schema(description = "Years of practice (0 if omitted)", example = "2")
        @Min(value = 0, message = "yearsOfPractice must be at least 0")
        @Max(value = 80, message = "yearsOfPractice must be at most 80")
        Integer yearsOfPractice
) {
}
