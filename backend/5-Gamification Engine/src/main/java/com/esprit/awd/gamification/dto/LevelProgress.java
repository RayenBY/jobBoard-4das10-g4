package com.esprit.awd.gamification.dto;

import com.esprit.awd.gamification.model.Level;

/**
 * Progression dans les niveaux pour un total de points donne (etudiant ou equipe).
 *
 * @param level             niveau actuel (null si aucun niveau n'est defini)
 * @param nextLevel         niveau suivant (null si le niveau maximum est atteint)
 * @param pointsToNextLevel points manquants pour le niveau suivant (null au niveau maximum)
 * @param progressPercent   avancement entre le niveau actuel et le suivant, de 0 a 100
 */
public record LevelProgress(Level level, Level nextLevel, Integer pointsToNextLevel, int progressPercent) {
}
