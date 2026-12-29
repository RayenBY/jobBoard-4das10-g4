package com.esprit.awd.gamification.controller;

import com.esprit.awd.gamification.dto.AvatarRequest;
import com.esprit.awd.gamification.model.Avatar;
import com.esprit.awd.gamification.service.AvatarService;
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

/** CRUD du catalogue d'avatars. La liste GET /avatars reste dans GamificationController. */
@RestController
@RequestMapping("/api/gamification/avatars")
@Tag(name = "Avatars", description = "Catalogue des avatars (creation, modification, suppression)")
public class AvatarController {

    private final AvatarService avatarService;

    public AvatarController(AvatarService avatarService) {
        this.avatarService = avatarService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un avatar")
    @ApiResponse(responseCode = "404", description = "Avatar introuvable", content = @Content)
    public Avatar get(@PathVariable Long id) {
        return avatarService.getAvatar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un avatar")
    @ApiResponse(responseCode = "201", description = "Avatar cree")
    @ApiResponse(responseCode = "400", description = "Nom manquant ou requiredPoints invalide", content = @Content)
    @ApiResponse(responseCode = "409", description = "Un avatar de ce nom existe deja", content = @Content)
    public Avatar create(@Valid @RequestBody AvatarRequest request) {
        return avatarService.createAvatar(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un avatar",
            description = "Les etudiants qui l'ont deja choisi le gardent.")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @ApiResponse(responseCode = "404", description = "Avatar introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Un autre avatar porte deja ce nom", content = @Content)
    public Avatar update(@PathVariable Long id, @Valid @RequestBody AvatarRequest request) {
        return avatarService.updateAvatar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un avatar",
            description = "Refuse (409) si au moins un etudiant a choisi cet avatar.")
    @ApiResponse(responseCode = "204", description = "Avatar supprime")
    @ApiResponse(responseCode = "404", description = "Avatar introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Avatar utilise par un etudiant", content = @Content)
    public void delete(@PathVariable Long id) {
        avatarService.deleteAvatar(id);
    }
}
