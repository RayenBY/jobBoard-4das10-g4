package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.ActionRequest;
import com.esprit.awd.gamification.dto.StudentProfileResponse;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.ActionType;
import com.esprit.awd.gamification.repository.ActionRecordRepository;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import com.esprit.awd.gamification.service.ActionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("h2")
class ActionServiceTests {

    @Autowired
    private ActionService actionService;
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

    private StudentProfileResponse record(long student, ActionType type, Long team, String eventId, Integer points) {
        return actionService.recordAction(new ActionRequest(student, type, team, eventId, points));
    }

    @Test
    void actionGivesDefaultPoints() {
        StudentProfileResponse p = record(800L, ActionType.ON_TIME_DELIVERABLE, null, null, null);
        assertEquals(50, p.totalPoints());
        assertEquals(1, actionRepository.countByStudentIdAndActionType(800L, ActionType.ON_TIME_DELIVERABLE));
        assertEquals("ON_TIME_DELIVERABLE",
                transactionRepository.findByStudentIdOrderByCreatedAtDesc(800L).get(0).getReason());
    }

    @Test
    void customPointsOverrideDefault() {
        assertEquals(7, record(801L, ActionType.PEER_HELP, null, null, 7).totalPoints());
    }

    @Test
    void repeatableActionsAccumulate() {
        record(802L, ActionType.PEER_HELP, null, null, null);
        StudentProfileResponse p = record(802L, ActionType.PEER_HELP, null, null, null);
        assertEquals(30, p.totalPoints());
        assertEquals(2, actionRepository.countByStudentIdAndActionType(802L, ActionType.PEER_HELP));
    }

    @Test
    void sameEventIdIsAppliedOnce() {
        record(803L, ActionType.REGULARITY, null, "act-evt-1", null);
        StudentProfileResponse p = record(803L, ActionType.REGULARITY, null, "act-evt-1", null);
        assertEquals(10, p.totalPoints());
        assertEquals(1, actionRepository.countByStudentIdAndActionType(803L, ActionType.REGULARITY));
    }

    @Test
    void oneTimeActionsCannotBeRepeated() {
        record(804L, ActionType.PROFILE_COMPLETED, null, null, null);
        assertThrows(IllegalStateException.class,
                () -> record(804L, ActionType.PROFILE_COMPLETED, null, null, null));
        record(804L, ActionType.FIRST_CONTRIBUTION, null, null, null);
        assertThrows(IllegalStateException.class,
                () -> record(804L, ActionType.FIRST_CONTRIBUTION, null, null, null));
        assertEquals(50, studentRepository.findByStudentId(804L).orElseThrow().getTotalPoints());
    }

    @Test
    void invalidPointsAreRefused() {
        assertThrows(InvalidRequestException.class, () -> record(805L, ActionType.PEER_HELP, null, null, 0));
        assertThrows(InvalidRequestException.class, () -> record(805L, ActionType.PEER_HELP, null, null, -5));
    }

    @Test
    void actionCountsForTheTeam() {
        record(806L, ActionType.PEER_HELP, 71L, null, null);
        assertTrue(teamRepository.existsById(71L));
        assertEquals(15, transactionRepository.sumPointsByTeamId(71L));
    }

    @Test
    void invalidTeamRollsBackTheAction() {
        assertThrows(InvalidRequestException.class, () -> record(807L, ActionType.PEER_HELP, 0L, null, null));
        assertEquals(0, actionRepository.countByStudentIdAndActionType(807L, ActionType.PEER_HELP));
    }
}
