package com.esprit.awd.gamification.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * @param name           nom de l'avatar (unique)
 * @param imageUrl       image affichee (optionnelle)
 * @param requiredPoints points necessaires pour le choisir (0 ou plus)
 */
public record AvatarRequest(
        @NotBlank String name,
        String imageUrl,
        @NotNull @Min(0) Integer requiredPoints) {
}
