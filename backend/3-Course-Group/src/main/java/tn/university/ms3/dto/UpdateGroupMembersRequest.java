package tn.university.ms3.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record UpdateGroupMembersRequest(
        List<@NotNull @Valid AddGroupMemberRequest> add,
        List<@NotNull @Positive Long> remove) {
}
