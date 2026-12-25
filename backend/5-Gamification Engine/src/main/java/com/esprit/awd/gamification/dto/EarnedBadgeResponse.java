package com.esprit.awd.gamification.dto;

import java.time.Instant;

public record EarnedBadgeResponse(
        Long badgeId,
        String name,
        String description,
        String condition,
        Instant earnedAt) {
}
