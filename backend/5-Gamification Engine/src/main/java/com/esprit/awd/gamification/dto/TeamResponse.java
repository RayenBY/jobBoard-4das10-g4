package com.esprit.awd.gamification.dto;

import com.esprit.awd.gamification.model.Level;

/** Equipe avec son total de points et sa jauge de progression (memes regles que pour un etudiant). */
public record TeamResponse(
        Long id,
        String name,
        String emblem,
        int totalPoints,
        Level level,
        Level nextLevel,
        Integer pointsToNextLevel,
        int progressPercent) {
}
