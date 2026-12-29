package com.esprit.awd.gamification.controller;

import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.CreateBadgeRequest;
import com.esprit.awd.gamification.dto.EarnedBadgeResponse;
import com.esprit.awd.gamification.dto.LeaderboardEntry;
import com.esprit.awd.gamification.dto.PagedResponse;
import com.esprit.awd.gamification.dto.PointsResponse;
import com.esprit.awd.gamification.dto.SelectAvatarRequest;
import com.esprit.awd.gamification.dto.StudentLevelResponse;
import com.esprit.awd.gamification.dto.StudentProfileResponse;
import com.esprit.awd.gamification.model.Avatar;
import com.esprit.awd.gamification.model.Badge;
import com.esprit.awd.gamification.model.Level;
import com.esprit.awd.gamification.model.PointTransaction;
import com.esprit.awd.gamification.repository.AvatarRepository;
import com.esprit.awd.gamification.repository.BadgeRepository;
import com.esprit.awd.gamification.repository.LevelRepository;
import com.esprit.awd.gamification.service.GamificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Route exposee par l'API Gateway : /api/gamification/** */
@RestController
@RequestMapping("/api/gamification")
@Tag(name = "Gamification", description = "Points, niveaux, badges, avatars et classement des étudiants")
public class GamificationController {

    private final GamificationService service;
    private final LevelRepository levelRepository;
    private final BadgeRepository badgeRepository;
    private final AvatarRepository avatarRepository;

    public GamificationController(GamificationService service,
                                  LevelRepository levelRepository,
                                  BadgeRepository badgeRepository,
                                  AvatarRepository avatarRepository) {
        this.service = service;
        this.levelRepository = levelRepository;
        this.badgeRepository = badgeRepository;
        this.avatarRepository = avatarRepository;
    }

    // ------------------------------------------------------------------ points

    @Operation(summary = "Ajouter ou retirer des points à un étudiant",
            description = "points > 0 : attribution ; points < 0 : retrait (refusé si le total devient négatif). "
                    + "Un même eventId n'est appliqué qu'une seule fois.")
    @ApiResponse(responseCode = "200", description = "Points mis à jour, profil renvoyé")
    @ApiResponse(responseCode = "400", description = "Requête invalide (studentId manquant, points = 0, teamId <= 0)", content = @Content)
    @ApiResponse(responseCode = "409", description = "Retrait supérieur au total de points", content = @Content)
    @PostMapping("/points")
    public StudentProfileResponse addPoints(@Valid @RequestBody AddPointsRequest request) {
        return service.addPoints(request);
    }

    @Operation(summary = "Récupérer le profil de gamification d'un étudiant")
    @ApiResponse(responseCode = "200", description = "Profil trouvé")
    @ApiResponse(responseCode = "404", description = "Étudiant introuvable", content = @Content)
    @GetMapping("/students/{studentId}")
    public StudentProfileResponse getProfile(@PathVariable Long studentId) {
        return service.getProfile(studentId);
    }

    @Operation(summary = "Total de points d'un étudiant")
    @ApiResponse(responseCode = "200", description = "Total de points")
    @ApiResponse(responseCode = "404", description = "Étudiant introuvable", content = @Content)
    @GetMapping("/students/{studentId}/points")
    public PointsResponse getPoints(@PathVariable Long studentId) {
        return service.getPoints(studentId);
    }

    @Operation(summary = "Niveau actuel d'un étudiant et progression vers le niveau suivant")
    @ApiResponse(responseCode = "200", description = "Niveau actuel, niveau suivant, pourcentage de progression")
    @ApiResponse(responseCode = "404", description = "Étudiant introuvable", content = @Content)
    @GetMapping("/students/{studentId}/level")
    public StudentLevelResponse getLevel(@PathVariable Long studentId) {
        return service.getLevel(studentId);
    }

    @Operation(summary = "Badges obtenus par un étudiant")
    @ApiResponse(responseCode = "200", description = "Liste des badges obtenus (avec la date d'obtention)")
    @ApiResponse(responseCode = "404", description = "Étudiant introuvable", content = @Content)
    @GetMapping("/students/{studentId}/badges")
    public List<EarnedBadgeResponse> getStudentBadges(@PathVariable Long studentId) {
        return service.getBadges(studentId);
    }

    @Operation(summary = "Historique des points d'un étudiant (paginé, du plus récent au plus ancien)")
    @ApiResponse(responseCode = "200", description = "Page de transactions")
    @ApiResponse(responseCode = "400", description = "page < 0 ou size hors de 1..100", content = @Content)
    @ApiResponse(responseCode = "404", description = "Étudiant introuvable", content = @Content)
    @GetMapping("/students/{studentId}/transactions")
    public PagedResponse<PointTransaction> getTransactions(@PathVariable Long studentId,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return service.getTransactions(studentId, page, size);
    }

    // ------------------------------------------------------------------ avatars

    @Operation(summary = "Choisir un avatar (si l'étudiant a assez de points)",
            description = "L'identifiant de l'avatar est envoyé dans le corps de la requête.")
    @ApiResponse(responseCode = "200", description = "Avatar sélectionné")
    @ApiResponse(responseCode = "400", description = "avatarId manquant", content = @Content)
    @ApiResponse(responseCode = "404", description = "Étudiant ou avatar introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Points insuffisants", content = @Content)
    @PutMapping("/students/{studentId}/avatar")
    public StudentProfileResponse selectAvatar(@PathVariable Long studentId,
                                               @Valid @RequestBody SelectAvatarRequest request) {
        return service.selectAvatar(studentId, request.avatarId());
    }

    @Operation(summary = "Choisir un avatar (ancienne URL, avatarId dans le chemin)",
            description = "Conservée pour compatibilité. Préférer PUT /students/{studentId}/avatar avec un corps JSON.",
            deprecated = true)
    @ApiResponse(responseCode = "200", description = "Avatar sélectionné")
    @ApiResponse(responseCode = "404", description = "Étudiant ou avatar introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Points insuffisants", content = @Content)
    @PutMapping("/students/{studentId}/avatar/{avatarId}")
    public StudentProfileResponse selectAvatarByPath(@PathVariable Long studentId, @PathVariable Long avatarId) {
        return service.selectAvatar(studentId, avatarId);
    }

    @Operation(summary = "Lister les avatars")
    @ApiResponse(responseCode = "200", description = "Liste des avatars")
    @GetMapping("/avatars")
    public List<Avatar> avatars() {
        return avatarRepository.findAll();
    }

    // ------------------------------------------------------------------ classement

    @Operation(summary = "Classement des étudiants par points",
            description = "Paramètre limit : nombre d'entrées (1 à 100, 10 par défaut).")
    @ApiResponse(responseCode = "200", description = "Classement")
    @ApiResponse(responseCode = "400", description = "limit hors de 1..100", content = @Content)
    @GetMapping("/leaderboard")
    public List<LeaderboardEntry> leaderboard(@RequestParam(defaultValue = "10") int limit) {
        return service.getLeaderboard(limit);
    }

    // ------------------------------------------------------------------ niveaux et badges

    @Operation(summary = "Lister les niveaux")
    @ApiResponse(responseCode = "200", description = "Liste des niveaux")
    @GetMapping("/levels")
    public List<Level> levels() {
        return levelRepository.findAll();
    }

    @Operation(summary = "Lister les badges disponibles")
    @ApiResponse(responseCode = "200", description = "Liste des badges")
    @GetMapping("/badges")
    public List<Badge> badges() {
        return badgeRepository.findAll();
    }

    @Operation(summary = "Créer un badge",
            description = "condition au format POINTS>=N. Les étudiants qui la remplissent déjà reçoivent le badge.")
    @ApiResponse(responseCode = "201", description = "Badge créé")
    @ApiResponse(responseCode = "400", description = "Nom ou condition manquant, condition invalide", content = @Content)
    @ApiResponse(responseCode = "409", description = "Un badge de ce nom existe déjà", content = @Content)
    @PostMapping("/badges")
    public ResponseEntity<Badge> createBadge(@Valid @RequestBody CreateBadgeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createBadge(request));
    }

    @Operation(summary = "Consulter un badge")
    @ApiResponse(responseCode = "200", description = "Badge")
    @ApiResponse(responseCode = "404", description = "Badge introuvable", content = @Content)
    @GetMapping("/badges/{id}")
    public Badge getBadge(@PathVariable Long id) {
        return service.getBadge(id);
    }

    @Operation(summary = "Modifier un badge",
            description = "Les badges deja obtenus sont conserves ; les etudiants qui remplissent la nouvelle condition le recoivent.")
    @ApiResponse(responseCode = "200", description = "Badge modifie")
    @ApiResponse(responseCode = "400", description = "Nom ou condition manquant, condition invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Badge introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Un autre badge porte deja ce nom", content = @Content)
    @PutMapping("/badges/{id}")
    public Badge updateBadge(@PathVariable Long id, @Valid @RequestBody CreateBadgeRequest request) {
        return service.updateBadge(id, request);
    }

    @Operation(summary = "Supprimer un badge",
            description = "Le badge est aussi retire des etudiants qui l'avaient obtenu.")
    @ApiResponse(responseCode = "204", description = "Badge supprime")
    @ApiResponse(responseCode = "404", description = "Badge introuvable", content = @Content)
    @DeleteMapping("/badges/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBadge(@PathVariable Long id) {
        service.deleteBadge(id);
    }
}
