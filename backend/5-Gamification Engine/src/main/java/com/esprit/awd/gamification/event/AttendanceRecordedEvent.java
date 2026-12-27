package com.esprit.awd.gamification.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Message publie par MS7 (Scheduling) quand une presence est enregistree
 * (exchange platform.events, cle attendance.recorded). Les champs inconnus sont ignores.
 *
 * @param eventId   (optionnel) identifiant unique ; sinon la cle est calculee avec sessionId et userId
 * @param sessionId seance concernee (nombre ou texte, tel que fourni par MS7)
 * @param userId    id de l'etudiant (profil MS2)
 * @param attended  true si l'etudiant etait present
 * @param teamId    (optionnel) equipe a laquelle les points sont comptes
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AttendanceRecordedEvent(String eventId, Object sessionId, Long userId,
                                      Boolean attended, Long teamId) {
}
