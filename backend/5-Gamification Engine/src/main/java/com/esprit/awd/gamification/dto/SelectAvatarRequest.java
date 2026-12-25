package com.esprit.awd.gamification.dto;

import jakarta.validation.constraints.NotNull;

public record SelectAvatarRequest(@NotNull Long avatarId) {
}
