package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Skill of the catalogue")
public record SkillResponse(Long id, String name, String category) {
}
