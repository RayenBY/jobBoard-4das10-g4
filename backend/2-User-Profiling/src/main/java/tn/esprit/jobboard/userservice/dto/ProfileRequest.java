package tn.esprit.jobboard.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.jobboard.userservice.entity.LearningStyle;

import java.util.UUID;

@Schema(description = "Data used to create or update a profile")
public record ProfileRequest(

        @Schema(description = "Id of the account. It is not changed on update.", example = "11111111-1111-1111-1111-111111111111")
        @NotNull(message = "accountId is required")
        UUID accountId,

        @Schema(description = "First name", example = "Lina")
        @NotBlank(message = "firstName is required")
        @Size(max = 50)
        String firstName,

        @Schema(description = "Last name", example = "Trabelsi")
        @NotBlank(message = "lastName is required")
        @Size(max = 50)
        String lastName,

        @Schema(description = "Email address", example = "lina@example.com")
        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid email address")
        String email,

        @Schema(example = "20123456")
        @Size(max = 20)
        String phone,

        @Schema(example = "Etudiante en 4e annee")
        @Size(max = 500)
        String bio,

        @Schema(example = "https://example.com/lina.png")
        @Size(max = 255)
        String avatarUrl,

        @Schema(example = "4eme annee")
        @Size(max = 50)
        String academicLevel,

        @Schema(example = "VISUAL")
        LearningStyle learningStyle,

        @Schema(description = "Hours available per week", example = "10")
        @Min(value = 0, message = "weeklyHours must be at least 0")
        @Max(value = 168, message = "weeklyHours must be at most 168")
        Integer weeklyHours
) {
}
