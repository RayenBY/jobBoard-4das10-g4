package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.jobboard.userservice.entity.LearningStyle;

import java.util.List;
import java.util.UUID;

@Schema(description = "Profile returned by the API")
public record ProfileResponse(

        @Schema(example = "1")
        Long id,

        UUID accountId,

        @Schema(example = "Lina")
        String firstName,

        @Schema(example = "Trabelsi")
        String lastName,

        @Schema(example = "lina@example.com")
        String email,

        String phone,
        String bio,
        String avatarUrl,
        String academicLevel,
        LearningStyle learningStyle,
        Integer weeklyHours,
        List<ProfileSkillResponse> skills,
        List<InterestResponse> interests
) {
}
