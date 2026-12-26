package com.esprit.awd.gamification.service;

import com.esprit.awd.gamification.dto.ActionRequest;
import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.StudentProfileResponse;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.ActionRecord;
import com.esprit.awd.gamification.model.ActionType;
import com.esprit.awd.gamification.repository.ActionRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class ActionService {

    /** Actions qui ne peuvent etre enregistrees qu'une seule fois par etudiant. */
    private static final Set<ActionType> ONCE_PER_STUDENT =
            Set.of(ActionType.PROFILE_COMPLETED, ActionType.FIRST_CONTRIBUTION);

    private final ActionRecordRepository actionRepository;
    private final GamificationService gamificationService;

    public ActionService(ActionRecordRepository actionRepository, GamificationService gamificationService) {
        this.actionRepository = actionRepository;
        this.gamificationService = gamificationService;
    }

    /**
     * Enregistre l'action puis attribue les points (raison = nom de l'action).
     * Un eventId deja traite ne change rien et renvoie simplement le profil.
     */
    @Transactional
    public StudentProfileResponse recordAction(ActionRequest request) {
        if (request.points() != null && request.points() <= 0) {
            throw new InvalidRequestException("points : doit etre strictement positif");
        }
        String eventId = (request.eventId() == null || request.eventId().isBlank()) ? null : request.eventId();
        if (eventId != null && actionRepository.existsByEventId(eventId)) {
            return gamificationService.getProfile(request.studentId());
        }
        if (ONCE_PER_STUDENT.contains(request.actionType())
                && actionRepository.countByStudentIdAndActionType(request.studentId(), request.actionType()) > 0) {
            throw new IllegalStateException("L'action " + request.actionType()
                    + " a deja ete enregistree pour l'etudiant " + request.studentId());
        }

        actionRepository.save(new ActionRecord(
                request.studentId(), request.actionType(), request.teamId(), eventId));

        int points = request.points() != null ? request.points() : request.actionType().getDefaultPoints();
        return gamificationService.addPoints(new AddPointsRequest(
                request.studentId(), points, request.actionType().name(), eventId, request.teamId()));
    }
}
