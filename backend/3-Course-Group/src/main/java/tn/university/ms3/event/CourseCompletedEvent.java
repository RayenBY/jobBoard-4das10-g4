package tn.university.ms3.event;

import java.time.LocalDateTime;

public record CourseCompletedEvent(
        String eventId,
        LocalDateTime occurredAt,
        Long enrollmentId,
        Long courseId,
        Long studentId) {
}
