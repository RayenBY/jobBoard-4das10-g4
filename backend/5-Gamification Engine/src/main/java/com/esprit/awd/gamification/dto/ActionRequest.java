package com.esprit.awd.gamification.dto;

import com.esprit.awd.gamification.model.ActionType;
import jakarta.validation.constraints.NotNull;

/**
 * @param studentId  etudiant qui a realise l'action
 * @param actionType PROFILE_COMPLETED, FIRST_CONTRIBUTION, ON_TIME_DELIVERABLE, PEER_HELP ou REGULARITY
 * @param teamId     (optionnel) equipe concernee, creee si elle n'existe pas
 * @param eventId    (optionnel) un meme eventId n'est applique qu'une fois
 * @param points     (optionnel) points a attribuer (> 0) ; par defaut ceux du type d'action
 */
public record ActionRequest(
        @NotNull Long studentId,
        @NotNull ActionType actionType,
        Long teamId,
        String eventId,
        Integer points) {
}
