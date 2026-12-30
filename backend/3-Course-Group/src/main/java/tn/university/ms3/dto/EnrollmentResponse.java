package tn.university.ms3.dto;

import java.time.LocalDateTime;
import tn.university.ms3.entity.EnrollmentStatus;

public record EnrollmentResponse(
        Long id,
        Long courseId,
        Long studentId,
        Double progress,
        EnrollmentStatus status,
        LocalDateTime enrolledAt,
        LocalDateTime completedAt) {
}
