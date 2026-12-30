package tn.university.ms3.dto;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import tn.university.ms3.entity.EnrollmentStatus;

@Schema(description = "Enrollment state returned by MS3.")
public record EnrollmentResponse(
        @Schema(description = "Enrollment identifier.", example = "12")
        Long id,
        @Schema(description = "Course identifier.", example = "3")
        Long courseId,
        @Schema(description = "Numeric student profile identifier.", example = "7")
        Long studentId,
        @Schema(description = "Course progress percentage.", example = "0.0")
        Double progress,
        @Schema(description = "Current enrollment status.", example = "ACTIVE")
        EnrollmentStatus status,
        @Schema(description = "Enrollment creation time.", example = "2025-05-15T10:30:00")
        LocalDateTime enrolledAt,
        @Schema(description = "Completion time; null until the enrollment is completed.", example = "2025-05-20T16:45:00")
        LocalDateTime completedAt) {
}
