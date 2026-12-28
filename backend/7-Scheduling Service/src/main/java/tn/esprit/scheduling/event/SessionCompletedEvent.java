package tn.esprit.scheduling.event;

public record SessionCompletedEvent(String eventId, Long sessionId, Long groupId,
                                    Long courseId, String title) {
}