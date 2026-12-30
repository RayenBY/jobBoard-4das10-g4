package com.awd.feedback.dto;

import com.awd.feedback.model.GroupHealth;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// groupId = identifiant de l'equipe dans MS5 (obligatoire a la creation, verifie dans le service)
public record GroupFollowUpRequest(
        @NotBlank String groupName,
        Long groupId,
        GroupHealth health,
        @Size(max = 1000) String teacherNote) {
}