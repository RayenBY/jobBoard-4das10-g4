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
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.jobboard.userservice.dto.ProfileInterestsRequest;
import tn.esprit.jobboard.userservice.dto.ProfileRequest;
import tn.esprit.jobboard.userservice.dto.ProfileResponse;
import tn.esprit.jobboard.userservice.dto.ProfileSkillsRequest;
import tn.esprit.jobboard.userservice.dto.ProgressResponse;
import tn.esprit.jobboard.userservice.service.ProfileService;
import tn.esprit.jobboard.userservice.service.ProgressService;

import java.net.URI;
import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/profiles")
@Tag(name = "Profiles", description = "Manage the learners' profiles")
public class ProfileController {

    private final ProfileService profileService;
    private final ProgressService progressService;

    public ProfileController(ProfileService profileService, ProgressService progressService) {
        this.profileService = profileService;
        this.progressService = progressService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TUTOR', 'ADMIN')")
    @Operation(summary = "List the profiles", description = "With ids (e.g. ?ids=1,2,3), returns only these profiles.")
    @ApiResponse(responseCode = "200", description = "List of profiles")
    public List<ProfileResponse> findAll(@RequestParam(required = false) List<Long> ids) {
        return ids == null ? profileService.findAll() : profileService.findByIds(ids);
    }

    @GetMapping("/me")
    @Operation(summary = "Get my profile", description = "The profile of the account of the token, with its numeric id.")
    @ApiResponse(responseCode = "200", description = "Profile found")
    @ApiResponse(responseCode = "404", description = "This account has no profile",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProfileResponse findMine(Principal user) {
        return profileService.findByAccountId(UUID.fromString(user.getName()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a profile by id")
    @ApiResponse(responseCode = "200", description = "Profile found")
    @ApiResponse(responseCode = "404", description = "Profile not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProfileResponse findById(@Parameter(description = "Profile id", example = "1") @PathVariable Long id) {
        return profileService.findById(id);
    }

    @GetMapping("/{id}/progress")
    @Operation(summary = "Get the points, level and badges of a profile", description = "Synchronous call to Gamification (OpenFeign).")
    @ApiResponse(responseCode = "200", description = "Progress found (0 points if the learner has none yet)")
    @ApiResponse(responseCode = "404", description = "Profile not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Gamification is unavailable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProgressResponse findProgress(@Parameter(description = "Profile id", example = "1") @PathVariable Long id) {
        return progressService.findByProfileId(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Create my profile", description = "The profile is linked to the account of the token.")
    @ApiResponse(responseCode = "201", description = "Profile created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "This account already has a profile",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<ProfileResponse> create(@Valid @RequestBody ProfileRequest request, Principal user) {
        // user.getName() = "sub" of the token = id of the Keycloak account
        ProfileResponse created = profileService.create(UUID.fromString(user.getName()), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @profileService.isOwner(#id, authentication.name)")
    @Operation(summary = "Update a profile", description = "The accountId is not changed.")
    @ApiResponse(responseCode = "200", description = "Profile updated")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Profile not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProfileResponse update(@Parameter(description = "Profile id", example = "1") @PathVariable Long id,
                                  @Valid @RequestBody ProfileRequest request) {
        return profileService.update(id, request);
    }

    @PutMapping("/{id}/skills")
    @PreAuthorize("@profileService.isOwner(#id, authentication.name)")
    @Operation(summary = "Set the skills of a profile", description = "The given list replaces the current one.")
    @ApiResponse(responseCode = "200", description = "Profile updated")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Profile or skill not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProfileResponse updateSkills(@Parameter(description = "Profile id", example = "1") @PathVariable Long id,
                                        @Valid @RequestBody ProfileSkillsRequest request) {
        return profileService.updateSkills(id, request);
    }

    @PutMapping("/{id}/interests")
    @PreAuthorize("@profileService.isOwner(#id, authentication.name)")
    @Operation(summary = "Set the interests of a profile", description = "The given list replaces the current one.")
    @ApiResponse(responseCode = "200", description = "Profile updated")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Profile or interest not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProfileResponse updateInterests(@Parameter(description = "Profile id", example = "1") @PathVariable Long id,
                                        @Valid @RequestBody ProfileInterestsRequest request) {
        return profileService.updateInterests(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @profileService.isOwner(#id, authentication.name)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a profile", description = "Its skills and interests are removed with it.")
    @ApiResponse(responseCode = "204", description = "Profile deleted")
    @ApiResponse(responseCode = "404", description = "Profile not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public void delete(@Parameter(description = "Profile id", example = "1") @PathVariable Long id) {
        profileService.delete(id);
    }
}
