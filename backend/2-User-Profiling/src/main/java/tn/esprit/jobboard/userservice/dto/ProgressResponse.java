package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Progress of a learner. The points, the level and the badges come from Gamification (MS5).")
public record ProgressResponse(

        @Schema(example = "1")
        Long profileId,

        @Schema(example = "Lina")
        String firstName,

        @Schema(example = "Trabelsi")
        String lastName,

        @Schema(description = "0 if the learner has no points yet", example = "120")
        int totalPoints,

        @Schema(description = "null if the learner has no points yet", example = "Apprentice")
        String level,

        @Schema(example = "[\"First Steps\"]")
        List<String> badges
) {
}
