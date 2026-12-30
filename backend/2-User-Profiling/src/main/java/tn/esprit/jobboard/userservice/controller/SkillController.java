package tn.esprit.jobboard.userservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.jobboard.userservice.dto.SkillRequest;
import tn.esprit.jobboard.userservice.dto.SkillResponse;
import tn.esprit.jobboard.userservice.service.SkillService;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
@Tag(name = "Skills", description = "Catalogue of skills")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping
    @Operation(summary = "List the skills of the catalogue")
    @ApiResponse(responseCode = "200", description = "List of skills")
    public List<SkillResponse> findAll() {
        return skillService.findAll();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TUTOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a skill to the catalogue")
    @ApiResponse(responseCode = "201", description = "Skill created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "This skill already exists",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public SkillResponse create(@Valid @RequestBody SkillRequest request) {
        return skillService.create(request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TUTOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a skill from the catalogue", description = "Refused while a profile uses it.")
    @ApiResponse(responseCode = "204", description = "Skill deleted")
    @ApiResponse(responseCode = "404", description = "Skill not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "This skill is used by a profile",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public void delete(@Parameter(description = "Skill id", example = "1") @PathVariable Long id) {
        skillService.delete(id);
    }
}
