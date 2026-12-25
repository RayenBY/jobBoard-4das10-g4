package com.esprit.awd.gamification.dto;

import com.esprit.awd.gamification.model.Level;

public record StudentLevelResponse(
        Long studentId,
        int totalPoints,
        Level level,
        Level nextLevel,
        Integer pointsToNextLevel,
        int progressPercent) {
}
