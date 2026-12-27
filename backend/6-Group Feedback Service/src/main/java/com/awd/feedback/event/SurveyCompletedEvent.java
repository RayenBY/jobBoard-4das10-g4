package com.awd.feedback.event;

// Message publie quand un sondage est clos. Aucun identifiant d'etudiant : l'anonymat est conserve.
public record SurveyCompletedEvent(
        String eventId,
        Long surveyId,
        String groupName,
        long responseCount,
        double averageScore) {
}