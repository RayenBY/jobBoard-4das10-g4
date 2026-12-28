package tn.esprit.scheduling.event;

public record AttendanceRecordedEvent(String eventId, Long sessionId, Long userId,
                                      Boolean attended, Long teamId) {
}