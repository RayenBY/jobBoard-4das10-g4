package com.esprit.awd.gamification.dto;

/** Contribution d'un etudiant a une equipe : points nets et part (%) du total de l'equipe. */
public record TeamContributionEntry(Long studentId, int points, int percent) {
}
