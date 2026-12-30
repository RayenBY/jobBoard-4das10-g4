package tn.university.ms3.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tn.university.ms3.entity.MemberRole;

public record AddGroupMemberRequest(
        @NotNull @Positive Long userId,
        @NotNull MemberRole role) {
}
