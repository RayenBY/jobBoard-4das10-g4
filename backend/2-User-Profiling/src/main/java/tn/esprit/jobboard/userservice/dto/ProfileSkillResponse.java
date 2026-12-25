package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A skill of the profile, with its level")
public record ProfileSkillResponse(Long skillId, String name, String category, int level, int yearsOfPractice) {
}
