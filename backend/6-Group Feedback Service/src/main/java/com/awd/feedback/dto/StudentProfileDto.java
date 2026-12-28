package com.awd.feedback.dto;

import java.util.List;

// Copie de la reponse de MS5 (StudentProfileResponse) : les noms de champs doivent rester identiques
public record StudentProfileDto(
        Long studentId,
        int totalPoints,
        LevelDto level,
        List<BadgeDto> badges,
        Long selectedAvatarId) {
}