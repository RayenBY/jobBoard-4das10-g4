package tn.esprit.mlclustering.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mlclustering.dto.AssignmentsResponse;
import tn.esprit.mlclustering.dto.RunCreatedResponse;
import tn.esprit.mlclustering.dto.RunRequest;
import tn.esprit.mlclustering.dto.RunResponse;
import tn.esprit.mlclustering.entity.Cluster;
import tn.esprit.mlclustering.entity.ClusteringRun;
import tn.esprit.mlclustering.entity.QualityReport;
import tn.esprit.mlclustering.entity.RunStatus;
import tn.esprit.mlclustering.service.RunService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/ml-clustering/runs")
@Tag(name = "Clustering runs", description = "Generation of balanced groups")
@ApiResponse(responseCode = "200", description = "OK")
@ApiResponse(responseCode = "401", description = "No valid token")
@ApiResponse(responseCode = "403", description = "Wrong role")
public class RunController {

    private final RunService runService;

    public RunController(RunService runService) {
        this.runService = runService;
    }

    @PostMapping
    @PreAuthorize("hasRole('TUTOR')")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Start a generation of groups. Then read the run until it is DONE or FAILED")
    @ApiResponse(responseCode = "202", description = "Accepted: the calculation runs in the background")
    @ApiResponse(responseCode = "400", description = "Impossible request")
    public ResponseEntity<RunCreatedResponse> create(@Valid @RequestBody RunRequest request, @AuthenticationPrincipal Jwt token) {
        ClusteringRun run = runService.create(request, token.getTokenValue());
        return ResponseEntity.accepted()
                .location(URI.create("/api/ml-clustering/runs/" + run.getId()))
                .body(new RunCreatedResponse(run.getId(), RunStatus.PENDING));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TUTOR', 'ADMIN')")
    @Operation(summary = "All the runs, the newest first")
    public List<RunResponse> findAll() {
        return runService.findAll().stream().map(RunResponse::of).toList();
    }

    @GetMapping("/{runId}")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Status and parameters of a run")
    @ApiResponse(responseCode = "404", description = "Unknown run")
    public RunResponse findById(@PathVariable String runId) {
        return RunResponse.of(runService.findById(runId));
    }

    @GetMapping("/{runId}/clusters")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Typical profiles found among the students")
    @ApiResponse(responseCode = "404", description = "Unknown run")
    @ApiResponse(responseCode = "409", description = "The run is not DONE")
    public List<Cluster> clusters(@PathVariable String runId) {
        return runService.findDone(runId).getClusters();
    }

    @GetMapping("/{runId}/assignments")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Proposed group of each student")
    @ApiResponse(responseCode = "404", description = "Unknown run")
    @ApiResponse(responseCode = "409", description = "The run is not DONE")
    public AssignmentsResponse assignments(@PathVariable String runId) {
        return AssignmentsResponse.of(runId, RunStatus.DONE, runService.findAssignments(runId));
    }

    @GetMapping("/{runId}/quality")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Quality of the proposed groups")
    @ApiResponse(responseCode = "404", description = "Unknown run")
    @ApiResponse(responseCode = "409", description = "The run is not DONE")
    public QualityReport quality(@PathVariable String runId) {
        return runService.findDone(runId).getQuality();
    }

    @DeleteMapping("/{runId}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a run and its groups")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "Unknown run")
    @ApiResponse(responseCode = "409", description = "The run is not finished")
    public void delete(@PathVariable String runId) {
        runService.delete(runId);
    }
}
