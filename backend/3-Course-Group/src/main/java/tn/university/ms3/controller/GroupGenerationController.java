package tn.university.ms3.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.university.ms3.dto.GroupGenerationAssignmentsResponse;
import tn.university.ms3.dto.GroupGenerationRequestBody;
import tn.university.ms3.dto.GroupGenerationRequestResponse;
import tn.university.ms3.dto.GroupGenerationStatusResponse;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.service.GroupGenerationService;

@RestController
@RequestMapping("/api")
@Tag(name = "Group generation", description = "Start and track ML clustering runs for active course enrollments.")
public class GroupGenerationController {

    private final GroupGenerationService groupGenerationService;

    public GroupGenerationController(GroupGenerationService groupGenerationService) {
        this.groupGenerationService = groupGenerationService;
    }

    @PostMapping("/courses/{courseId}/group-generation-requests")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Request ML group generation",
            description = "MS3 supplies the course and its ACTIVE enrollment IDs. MS4 verifies the profiles asynchronously.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "MS4 accepted the run.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Invalid clustering parameters or fewer than three ACTIVE enrollments."),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller must have the TUTOR role."),
            @ApiResponse(responseCode = "404", description = "The course does not exist."),
            @ApiResponse(responseCode = "503", description = "MS4 is unavailable or returned an invalid response.")
    })
    public GroupGenerationRequestResponse create(
            @Parameter(description = "Numeric course identifier.", example = "12") @PathVariable Long courseId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Tutor-selected generation parameters; student IDs are read from ACTIVE enrollments.",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"groupCount\":2,\"criteria\":{\"academicLevel\":0.4,\"skills\":0.4,\"learningStyle\":0.2},\"k\":2,\"algorithm\":\"KMEANS\"}")))
            @Valid @RequestBody GroupGenerationRequestBody request,
            @AuthenticationPrincipal Jwt jwt) {
        return groupGenerationService.create(courseId, request, jwt == null ? null : jwt.getSubject());
    }

    @GetMapping("/group-generation-requests/{requestId}")
    @Operation(summary = "Get a generation run status",
            description = "Returns the current status from MS4 for the request created by the same tutor.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Run status returned.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller must have the TUTOR role."),
            @ApiResponse(responseCode = "404", description = "The request or MS4 run does not exist."),
            @ApiResponse(responseCode = "503", description = "MS4 is unavailable.")
    })
    public GroupGenerationStatusResponse status(
            @Parameter(description = "MS3 generation request identifier.", example = "1") @PathVariable Long requestId,
            @AuthenticationPrincipal Jwt jwt) {
        return groupGenerationService.getStatus(requestId, jwt == null ? null : jwt.getSubject());
    }

    @GetMapping("/group-generation-requests/{requestId}/assignments")
    @Operation(summary = "Get generated assignments",
            description = "Assignments are available only after the MS4 run reaches DONE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Assignments returned.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller must have the TUTOR role."),
            @ApiResponse(responseCode = "404", description = "The request or MS4 run does not exist."),
            @ApiResponse(responseCode = "409", description = "The MS4 run is not DONE yet."),
            @ApiResponse(responseCode = "503", description = "MS4 is unavailable.")
    })
    public GroupGenerationAssignmentsResponse assignments(
            @Parameter(description = "MS3 generation request identifier.", example = "1") @PathVariable Long requestId,
            @AuthenticationPrincipal Jwt jwt) {
        return groupGenerationService.getAssignments(requestId, jwt == null ? null : jwt.getSubject());
    }

    @PostMapping("/group-generation-requests/{requestId}/groups")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create the study groups",
            description = "Saves the groups proposed by MS4 with their members. Each group can then be published.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Study groups created.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller must have the TUTOR role."),
            @ApiResponse(responseCode = "404", description = "The request or MS4 run does not exist."),
            @ApiResponse(responseCode = "409", description = "The run is not DONE yet, or a student already has a group in this course."),
            @ApiResponse(responseCode = "503", description = "MS4 is unavailable.")
    })
    public List<StudyGroup> createGroups(
            @Parameter(description = "MS3 generation request identifier.", example = "1") @PathVariable Long requestId,
            @AuthenticationPrincipal Jwt jwt) {
        return groupGenerationService.createGroups(requestId, jwt == null ? null : jwt.getSubject());
    }
}
