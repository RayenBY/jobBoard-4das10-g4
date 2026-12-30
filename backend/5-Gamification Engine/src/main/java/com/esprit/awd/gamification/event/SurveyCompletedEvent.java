package com.esprit.awd.gamification.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Message publie par MS6 (Group Feedback) quand un sondage est cloture
 * (exchange platform.events, cle feedback.survey.completed). Les champs inconnus sont ignores.
 * Il ne contient aucun identifiant d'etudiant : les reponses sont anonymes, les points vont a l'equipe.
 *
 * @param eventId       identifiant unique de l'evenement (evite de traiter deux fois le meme)
 * @param surveyId      sondage concerne
 * @param groupName     nom du groupe, qui sert a retrouver l'equipe
 * @param responseCount nombre de reponses
 * @param averageScore  moyenne des scores (de 1 a 5)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SurveyCompletedEvent(String eventId, Long surveyId, String groupName,
                                   Long responseCount, Double averageScore) {
}
