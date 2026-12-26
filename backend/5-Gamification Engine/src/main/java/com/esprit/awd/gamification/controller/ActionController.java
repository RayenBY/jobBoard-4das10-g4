package com.esprit.awd.gamification.controller;

import com.esprit.awd.gamification.dto.ActionRequest;
import com.esprit.awd.gamification.dto.StudentProfileResponse;
import com.esprit.awd.gamification.service.ActionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gamification/actions")
@Tag(name = "Actions", description = "Actions des etudiants (profil complete, entraide, livrable a l'heure...)")
public class ActionController {

    private final ActionService actionService;

    public ActionController(ActionService actionService) {
        this.actionService = actionService;
    }

    @PostMapping
    @Operation(summary = "Enregistrer une action et attribuer ses points",
            description = "Points par defaut : PROFILE_COMPLETED 20, FIRST_CONTRIBUTION 30, "
                    + "ON_TIME_DELIVERABLE 50, PEER_HELP 15, REGULARITY 10. "
                    + "PROFILE_COMPLETED et FIRST_CONTRIBUTION ne comptent qu'une fois par etudiant. "
                    + "Un meme eventId n'est applique qu'une seule fois.")
    @ApiResponse(responseCode = "200", description = "Action enregistree, profil renvoye")
    @ApiResponse(responseCode = "400", description = "Requete invalide (studentId, actionType, points, teamId)", content = @Content)
    @ApiResponse(responseCode = "409", description = "Action unique deja enregistree", content = @Content)
    public StudentProfileResponse record(@Valid @RequestBody ActionRequest request) {
        return actionService.recordAction(request);
    }
}
