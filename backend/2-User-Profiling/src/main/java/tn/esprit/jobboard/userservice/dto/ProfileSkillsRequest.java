package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(description = "All the skills of the profile: this list replaces the current one")
public record ProfileSkillsRequest(

        @NotNull(message = "skills is required")
        List<@NotNull(message = "a skill cannot be null") @Valid ProfileSkillRequest> skills
) {
}
