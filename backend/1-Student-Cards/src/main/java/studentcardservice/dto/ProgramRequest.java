package studentcardservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import studentcardservice.entity.ProgramType;

// What the client sends to create a program. Colors look like #B00020
public record ProgramRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull ProgramType type,
        @Size(max = 255) String className,
        @Size(max = 255) String level,
        @Size(max = 255) String academicYear,
        @Pattern(regexp = "#[0-9A-Fa-f]{6}") String backgroundColor,
        @Pattern(regexp = "#[0-9A-Fa-f]{6}") String foregroundColor
) {
}
