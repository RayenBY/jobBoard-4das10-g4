package tn.university.ms3.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.media.Schema;
import tn.university.ms3.entity.MemberRole;

@Schema(description = "A member to add to a study group.", example = "{\"userId\":7,\"role\":\"MEMBER\"}")
public record AddGroupMemberRequest(
        @Schema(description = "Numeric user/profile identifier.", example = "7")
        @NotNull @Positive Long userId,
        @Schema(description = "Existing group-member role.", allowableValues = {"OWNER", "MEMBER"}, example = "MEMBER")
        @NotNull MemberRole role) {
}
