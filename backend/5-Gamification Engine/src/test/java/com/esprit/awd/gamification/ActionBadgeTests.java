package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.ActionRequest;
import com.esprit.awd.gamification.dto.CreateBadgeRequest;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.ActionType;
import com.esprit.awd.gamification.repository.ActionRecordRepository;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import com.esprit.awd.gamification.service.ActionService;
import com.esprit.awd.gamification.service.GamificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("h2")
class ActionBadgeTests {

    @Autowired
    private ActionService actionService;
    @Autowired
    private GamificationService service;
    @Autowired
    private ActionRecordRepository actionRepository;
    @Autowired
    private PointTransactionRepository transactionRepository;
    @Autowired
    private StudentBadgeRepository studentBadgeRepository;
    @Autowired
    private StudentGamificationRepository studentRepository;
    @Autowired
    private TeamRepository teamRepository;

    @BeforeEach
    void clean() {
        actionRepository.deleteAll();
        studentBadgeRepository.deleteAll();
        transactionRepository.deleteAll();
        studentRepository.deleteAll();
        teamRepository.deleteAll();
    }

    private void act(long student, ActionType type) {
        actionService.recordAction(new ActionRequest(student, type, null, null, null));
    }

    private boolean hasBadge(long student, String name) {
        return service.getBadges(student).stream().anyMatch(b -> name.equals(b.name()));
    }

    @Test
    void profileCompletedAwardsItsBadge() {
        act(900L, ActionType.PROFILE_COMPLETED);
        assertTrue(hasBadge(900L, "Profil complet"));
        assertFalse(hasBadge(900L, "Premiere contribution"));
    }

    @Test
    void firstContributionAwardsItsBadge() {
        act(901L, ActionType.FIRST_CONTRIBUTION);
        assertTrue(hasBadge(901L, "Premiere contribution"));
    }

    @Test
    void peerHelpBadgeNeedsThreeActions() {
        act(902L, ActionType.PEER_HELP);
        act(902L, ActionType.PEER_HELP);
        assertFalse(hasBadge(902L, "Esprit d'entraide"));
        act(902L, ActionType.PEER_HELP);
        assertTrue(hasBadge(902L, "Esprit d'entraide"));
    }

    @Test
    void onTimeAndRegularityBadgesUseTheirThresholds() {
        for (int i = 0; i < 3; i++) {
            act(903L, ActionType.ON_TIME_DELIVERABLE);
        }
        assertTrue(hasBadge(903L, "Toujours a l'heure"));
        for (int i = 0; i < 4; i++) {
            act(904L, ActionType.REGULARITY);
        }
        assertFalse(hasBadge(904L, "Regularite"));
        act(904L, ActionType.REGULARITY);
        assertTrue(hasBadge(904L, "Regularite"));
    }

    @Test
    void newActionBadgeIsAwardedRetroactively() {
        act(905L, ActionType.PEER_HELP);
        act(905L, ActionType.PEER_HELP);
        service.createBadge(new CreateBadgeRequest("Double aide", "2 aides", "ACTION:PEER_HELP>=2"));
        assertTrue(hasBadge(905L, "Double aide"));
    }

    @Test
    void invalidActionConditionsAreRefused() {
        assertThrows(InvalidRequestException.class,
                () -> service.createBadge(new CreateBadgeRequest("Bad1", "x", "ACTION:UNKNOWN>=1")));
        assertThrows(InvalidRequestException.class,
                () -> service.createBadge(new CreateBadgeRequest("Bad2", "x", "ACTION:PEER_HELP>=0")));
        assertThrows(InvalidRequestException.class,
                () -> service.createBadge(new CreateBadgeRequest("Bad3", "x", "ACTION:peer_help>=1")));
    }
}
