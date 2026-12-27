package com.awd.feedback.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record SurveyResponseRequest(
        @Min(1) @Max(5) int score,
        @Size(max = 1000) String comment) {
}