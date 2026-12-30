package tn.university.ms3.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import tn.university.ms3.dto.EnrollmentResponse;
import tn.university.ms3.service.EnrollmentService;

@RestController
@RequestMapping("/api/enrollments")
@CrossOrigin
@Tag(name = "Enrollments", description = "Complete an existing course enrollment.")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/{id}/complete")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Complete an enrollment", description = "Marks an active enrollment as completed and records a CourseCompleted event in the transactional outbox.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enrollment completed.", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "The enrollment path identifier is not a valid integer."),
            @ApiResponse(responseCode = "401", description = "A valid Bearer token is required."),
            @ApiResponse(responseCode = "403", description = "The caller does not have the TUTOR or ADMIN role."),
            @ApiResponse(responseCode = "404", description = "No enrollment exists with this identifier."),
            @ApiResponse(responseCode = "409", description = "The enrollment cannot be completed from its current status.")
    })
    public EnrollmentResponse complete(
            @Parameter(description = "Numeric enrollment identifier.", example = "1") @PathVariable Long id) {
        return enrollmentService.complete(id);
    }
}
