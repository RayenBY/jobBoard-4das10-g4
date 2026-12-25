package com.esprit.awd.gamification.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * @param name        nom du badge (unique)
 * @param description description affichee
 * @param condition   regle d'obtention, ex. "POINTS>=200"
 */
public record CreateBadgeRequest(
        @NotBlank String name,
        String description,
        @NotBlank String condition) {
}
