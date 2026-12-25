package com.esprit.awd.gamification.dto;

/** Une ligne du classement des equipes (rank commence a 1). */
public record TeamLeaderboardEntry(
        int rank,
        Long teamId,
        String name,
        String emblem,
        int totalPoints,
        String levelName) {
}
