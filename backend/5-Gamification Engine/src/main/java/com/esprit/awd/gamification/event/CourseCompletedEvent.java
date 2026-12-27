package com.esprit.awd.gamification.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Message publie par MS3 (Course / Group) quand un etudiant termine un cours
 * (exchange platform.events, cle course.completed). Les champs inconnus sont ignores.
 *
 * @param eventId   identifiant unique de l'evenement (un meme eventId n'est applique qu'une fois)
 * @param studentId id du profil de l'etudiant (MS2)
 * @param courseId  cours termine (information)
 * @param teamId    (optionnel) equipe a laquelle les points sont comptes
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CourseCompletedEvent(String eventId, Long studentId, Long courseId, Long teamId) {
}
