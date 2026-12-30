package tn.university.ms3.dto;

import java.time.LocalDateTime;
import tn.university.ms3.entity.MemberRole;

public record GroupMemberResponse(Long id, Long userId, MemberRole role, LocalDateTime joinedAt) {
}
