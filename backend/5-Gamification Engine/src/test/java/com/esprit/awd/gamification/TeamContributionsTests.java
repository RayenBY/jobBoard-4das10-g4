package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.TeamContributionsResponse;
import com.esprit.awd.gamification.dto.TeamRequest;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import com.esprit.awd.gamification.service.GamificationService;
import com.esprit.awd.gamification.service.TeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("h2")
class TeamContributionsTests {

    @Autowired
    private GamificationService service;
    @Autowired
    private TeamService teamService;
    @Autowired
    private TeamRepository teamRepository;
    @Autowired
    private PointTransactionRepository transactionRepository;
    @Autowired
    private StudentBadgeRepository studentBadgeRepository;
    @Autowired
    private StudentGamificationRepository studentRepository;

    @BeforeEach
    void clean() {
        studentBadgeRepository.deleteAll();
        transactionRepository.deleteAll();
        studentRepository.deleteAll();
        teamRepository.deleteAll();
    }

    @Test
    void contributionsAreSplitByMember() {
        service.addPoints(new AddPointsRequest(600L, 30, "A", null, 61L));
        service.addPoints(new AddPointsRequest(601L, 70, "B", null, 61L));
        service.addPoints(new AddPointsRequest(600L, 20, "C", null, 61L));
        service.addPoints(new AddPointsRequest(602L, 999, "autre equipe", null, 62L));

        TeamContributionsResponse r = teamService.getContributions(61L);
        assertEquals(120, r.totalPoints());
        assertEquals(2, r.members().size());
        assertEquals(601L, r.members().get(0).studentId());
        assertEquals(70, r.members().get(0).points());
        assertEquals(58, r.members().get(0).percent());
        assertEquals(600L, r.members().get(1).studentId());
        assertEquals(50, r.members().get(1).points());
        assertEquals(42, r.members().get(1).percent());
    }

    @Test
    void withdrawalsAreDeductedAndNeverNegative() {
        service.addPoints(new AddPointsRequest(610L, 100, "A", null, 63L));
        service.addPoints(new AddPointsRequest(610L, -40, "B", null, 63L));
        TeamContributionsResponse r = teamService.getContributions(63L);
        assertEquals(60, r.members().get(0).points());
        assertEquals(100, r.members().get(0).percent());
    }

    @Test
    void teamWithoutPointsHasNoMembers() {
        teamService.createTeam(new TeamRequest(64L, "Vide", null));
        TeamContributionsResponse r = teamService.getContributions(64L);
        assertEquals(0, r.totalPoints());
        assertTrue(r.members().isEmpty());
    }

    @Test
    void unknownTeamIs404() {
        assertThrows(NoSuchElementException.class, () -> teamService.getContributions(999L));
    }
}
