package com.awd.feedback.dto;

import com.awd.feedback.model.GroupHealth;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GroupFollowUpRequest(
        @NotBlank String groupName,
        GroupHealth health,
        @Size(max = 1000) String teacherNote) {
}