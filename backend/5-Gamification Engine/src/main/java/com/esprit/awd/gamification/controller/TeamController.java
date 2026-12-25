package com.esprit.awd.gamification.controller;

import com.esprit.awd.gamification.dto.TeamRequest;
import com.esprit.awd.gamification.dto.TeamResponse;
import com.esprit.awd.gamification.model.Team;
import com.esprit.awd.gamification.service.TeamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/gamification/teams")
@Tag(name = "Equipes", description = "Gestion des equipes (groupId, nom, embleme)")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer une equipe (id = groupId)")
    @ApiResponse(responseCode = "201", description = "Equipe creee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @ApiResponse(responseCode = "409", description = "Equipe deja existante", content = @Content)
    public Team create(@Valid @RequestBody TeamRequest request) {
        return teamService.createTeam(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier le nom et l'embleme d'une equipe")
    @ApiResponse(responseCode = "404", description = "Equipe introuvable", content = @Content)
    public Team update(@PathVariable Long id, @Valid @RequestBody TeamRequest request) {
        return teamService.updateTeam(id, request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une equipe",
            description = "Renvoie aussi le total de points de l'equipe, son niveau et la jauge de progression.")
    @ApiResponse(responseCode = "404", description = "Equipe introuvable", content = @Content)
    public TeamResponse get(@PathVariable Long id) {
        return teamService.getTeamDetails(id);
    }

    @GetMapping
    @Operation(summary = "Lister les equipes")
    public List<Team> list() {
        return teamService.getTeams();
    }
}
