package tn.university.ms3.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Input required to enroll a student in a course.", example = "{\"studentId\":1}")
public record EnrollmentRequest(@NotNull @Positive Long studentId) {
}
