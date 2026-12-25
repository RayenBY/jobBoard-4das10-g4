package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data used to add a skill to the catalogue")
public record SkillRequest(

        @Schema(description = "Unique name", example = "Docker")
        @NotBlank(message = "name is required")
        @Size(max = 100)
        String name,

        @Schema(example = "DevOps")
        @Size(max = 100)
        String category
) {
}
