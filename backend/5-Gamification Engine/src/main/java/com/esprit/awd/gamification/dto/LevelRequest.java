package com.esprit.awd.gamification.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * @param name           nom du niveau (unique)
 * @param requiredPoints points necessaires pour l'atteindre (0 ou plus, unique)
 */
public record LevelRequest(
        @NotBlank String name,
        @NotNull @Min(0) Integer requiredPoints) {
}
