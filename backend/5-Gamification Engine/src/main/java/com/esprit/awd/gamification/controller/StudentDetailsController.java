package com.esprit.awd.gamification.controller;

import com.esprit.awd.gamification.dto.StudentWithProfile;
import com.esprit.awd.gamification.service.StudentDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gamification")
@Tag(name = "Communication synchrone", description = "Appels OpenFeign vers les autres microservices")
public class StudentDetailsController {

    private final StudentDetailsService detailsService;

    public StudentDetailsController(StudentDetailsService detailsService) {
        this.detailsService = detailsService;
    }

    @GetMapping("/students/{studentId}/user-profile")
    @Operation(summary = "Etudiant + identite (appel OpenFeign vers MS2 user-service)",
            description = "Combine le profil de MS2 (GET /api/profiles/{id}) et les points, niveau et badges de MS5.")
    @ApiResponse(responseCode = "200", description = "Profil MS2 + gamification (null si aucun point)")
    @ApiResponse(responseCode = "404", description = "Profil introuvable dans MS2", content = @Content)
    @ApiResponse(responseCode = "502", description = "Reponse illisible de MS2", content = @Content)
    @ApiResponse(responseCode = "503", description = "MS2 arrete ou absent d'Eureka", content = @Content)
    public StudentWithProfile getStudentWithProfile(@PathVariable Long studentId) {
        return detailsService.getStudentWithProfile(studentId);
    }
}
