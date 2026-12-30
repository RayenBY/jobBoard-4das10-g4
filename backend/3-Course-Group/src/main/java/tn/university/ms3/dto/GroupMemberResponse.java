package tn.university.ms3.dto;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;
import tn.university.ms3.entity.MemberRole;

@Schema(description = "A study-group member and its assigned role.")
public record GroupMemberResponse(
        @Schema(description = "Group membership identifier.", example = "21") Long id,
        @Schema(description = "Numeric user/profile identifier.", example = "7") Long userId,
        @Schema(description = "Role assigned within the study group.", example = "MEMBER") MemberRole role,
        @Schema(description = "Time the membership was created.", example = "2025-05-15T10:30:00") LocalDateTime joinedAt) {
}
