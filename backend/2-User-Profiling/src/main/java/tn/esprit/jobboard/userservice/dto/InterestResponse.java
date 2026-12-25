package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Interest of the catalogue")
public record InterestResponse(Long id, String name, String category) {
}
