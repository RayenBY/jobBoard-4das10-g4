package tn.university.ms3.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Membership changes. Existing members are retained unless their IDs appear in remove.",
        example = "{\"add\":[{\"userId\":7,\"role\":\"MEMBER\"}],\"remove\":[9]}")
public record UpdateGroupMembersRequest(
        @ArraySchema(schema = @Schema(implementation = AddGroupMemberRequest.class),
                arraySchema = @Schema(description = "Members to add. Existing members are not added again."))
        List<@NotNull @Valid AddGroupMemberRequest> add,
        @ArraySchema(schema = @Schema(type = "integer", format = "int64", example = "9"),
                arraySchema = @Schema(description = "Numeric user IDs to remove from this group."))
        List<@NotNull @Positive Long> remove) {
}
