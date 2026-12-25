package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

@Schema(description = "All the interests of the profile: this list replaces the current one")
public record ProfileInterestsRequest(

        @Schema(description = "Ids of interests of the catalogue", example = "[1, 2]")
        @NotNull(message = "interestIds is required")
        Set<@NotNull(message = "an id cannot be null") Long> interestIds
) {
}
