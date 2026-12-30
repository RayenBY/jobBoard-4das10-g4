package tn.university.ms3.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.university.ms3.service.GroupPublicationService;

@RestController
@RequestMapping("/api/groups")
@Tag(name = "Study groups", description = "Read study groups and manage their membership.")
public class GroupPublicationController {

    private final GroupPublicationService groupPublicationService;

    public GroupPublicationController(GroupPublicationService groupPublicationService) {
        this.groupPublicationService = groupPublicationService;
    }

    @PostMapping("/{id}/publish")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Publish a study group",
            description = "Sends group.published to RabbitMQ. MS7 then creates the kickoff session of the group.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "The event is saved and will be sent."),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller is not ADMIN or the TUTOR of the course."),
            @ApiResponse(responseCode = "404", description = "No study group exists with this identifier."),
            @ApiResponse(responseCode = "409", description = "The group has no students.")
    })
    public void publish(
            @Parameter(description = "Numeric study group identifier.", example = "1") @PathVariable Long id) {
        groupPublicationService.publish(id);
    }
}
