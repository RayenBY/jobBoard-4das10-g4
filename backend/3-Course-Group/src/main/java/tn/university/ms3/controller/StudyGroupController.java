package tn.university.ms3.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import tn.university.ms3.dto.GroupMemberResponse;
import tn.university.ms3.dto.UpdateGroupMembersRequest;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.service.StudyGroupService;

@RestController
@RequestMapping("/api/groups")
@Tag(name = "Study groups", description = "Read study groups and manage their membership.")
public class StudyGroupController {

    private final StudyGroupService studyGroupService;

    public StudyGroupController(StudyGroupService studyGroupService) {
        this.studyGroupService = studyGroupService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a study group", description = "Returns one study group with its course by numeric identifier.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Study group returned.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller has no recognized SKILLOOM role."),
            @ApiResponse(responseCode = "400", description = "The path identifier is not a valid integer."),
            @ApiResponse(responseCode = "404", description = "No study group exists with this identifier.")
    })
    public StudyGroup findById(
            @Parameter(description = "Numeric study group identifier.", example = "1") @PathVariable Long id) {
        return studyGroupService.findById(id);
    }

    @PutMapping("/{id}/members")
    @Operation(summary = "Update study group membership", description = "Adds requested members and removes only the explicitly listed user IDs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Updated membership list returned.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "The path identifier or body is invalid, including duplicate or overlapping IDs."),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller does not have the TUTOR or ADMIN role."),
            @ApiResponse(responseCode = "404", description = "The group or a requested user profile was not found."),
            @ApiResponse(responseCode = "503", description = "MS2 could not verify a requested user profile.")
    })
    public List<GroupMemberResponse> updateMembers(
            @Parameter(description = "Numeric study group identifier.", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Lists members to add and IDs to remove. Send JSON encoded as UTF-8.",
                    required = true,
                    content = @Content(mediaType = "application/json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = UpdateGroupMembersRequest.class),
                            examples = @ExampleObject(value = "{\"add\":[{\"userId\":7,\"role\":\"MEMBER\"}],\"remove\":[9]}")))
            @Valid @RequestBody UpdateGroupMembersRequest request) {
        return studyGroupService.updateMembers(id, request);
    }
}
