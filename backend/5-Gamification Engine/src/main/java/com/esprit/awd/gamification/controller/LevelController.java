package com.esprit.awd.gamification.controller;

import com.esprit.awd.gamification.dto.LevelRequest;
import com.esprit.awd.gamification.model.Level;
import com.esprit.awd.gamification.service.LevelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** CRUD des niveaux. La liste GET /levels reste dans GamificationController. */
@RestController
@RequestMapping("/api/gamification/levels")
@Tag(name = "Niveaux", description = "Gestion des niveaux (seuils de points)")
public class LevelController {

    private final LevelService levelService;

    public LevelController(LevelService levelService) {
        this.levelService = levelService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un niveau")
    @ApiResponse(responseCode = "404", description = "Niveau introuvable", content = @Content)
    public Level get(@PathVariable Long id) {
        return levelService.getLevel(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un niveau",
            description = "Le niveau courant de tous les etudiants est recalcule.")
    @ApiResponse(responseCode = "201", description = "Niveau cree")
    @ApiResponse(responseCode = "400", description = "Nom manquant ou requiredPoints invalide", content = @Content)
    @ApiResponse(responseCode = "409", description = "Nom ou seuil deja utilise", content = @Content)
    public Level create(@Valid @RequestBody LevelRequest request) {
        return levelService.createLevel(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un niveau",
            description = "Le niveau de base (0 point) garde son seuil. Le niveau courant des etudiants est recalcule.")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @ApiResponse(responseCode = "404", description = "Niveau introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Nom ou seuil deja utilise, ou seuil du niveau de base modifie", content = @Content)
    public Level update(@PathVariable Long id, @Valid @RequestBody LevelRequest request) {
        return levelService.updateLevel(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un niveau",
            description = "Refuse (409) pour le niveau de base (0 point). Le niveau courant des etudiants est recalcule.")
    @ApiResponse(responseCode = "204", description = "Niveau supprime")
    @ApiResponse(responseCode = "404", description = "Niveau introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Niveau de base non supprimable", content = @Content)
    public void delete(@PathVariable Long id) {
        levelService.deleteLevel(id);
    }
}
