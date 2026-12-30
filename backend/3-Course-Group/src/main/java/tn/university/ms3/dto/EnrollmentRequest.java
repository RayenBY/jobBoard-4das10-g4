package tn.university.ms3.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EnrollmentRequest(@NotNull @Positive Long studentId) {
}
