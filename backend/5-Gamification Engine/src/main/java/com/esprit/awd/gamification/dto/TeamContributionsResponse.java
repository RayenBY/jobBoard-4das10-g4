package com.esprit.awd.gamification.dto;

import java.util.List;

/** Repartition des contributions d'une equipe, du plus gros contributeur au plus petit. */
public record TeamContributionsResponse(Long teamId, int totalPoints, List<TeamContributionEntry> members) {
}
