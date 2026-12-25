package com.esprit.awd.gamification.dto;

import jakarta.validation.constraints.NotBlank;

/** Corps de POST /teams (groupId obligatoire) et de PUT /teams/{id} (groupId ignore). */
public record TeamRequest(Long groupId, @NotBlank String name, String emblem) {
}
