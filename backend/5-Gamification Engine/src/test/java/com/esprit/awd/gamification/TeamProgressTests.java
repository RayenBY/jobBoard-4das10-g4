package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.TeamResponse;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("h2")
class TeamProgressTests {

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
    void teamWithoutPointsIsAtZero() {
        teamService.createTeam(new TeamRequest(20L, "Vide", null));
        TeamResponse team = teamService.getTeamDetails(20L);
        assertEquals(0, team.totalPoints());
        assertEquals("Vide", team.name());
        assertNotNull(team.level());
        assertNotNull(team.nextLevel());
    }

    @Test
    void teamTotalSumsAllItsMembers() {
        service.addPoints(new AddPointsRequest(400L, 60, "A", null, 21L));
        service.addPoints(new AddPointsRequest(401L, 70, "B", null, 21L));
        service.addPoints(new AddPointsRequest(402L, 500, "autre equipe", null, 22L));
        TeamResponse team = teamService.getTeamDetails(21L);
        assertEquals(130, team.totalPoints());
        assertEquals(service.computeProgress(130).level().getId(), team.level().getId());
        assertEquals(service.computeProgress(130).progressPercent(), team.progressPercent());
        assertTrue(team.pointsToNextLevel() > 0);
    }

    @Test
    void withdrawalsReduceTeamTotal() {
        service.addPoints(new AddPointsRequest(403L, 100, "A", null, 23L));
        service.addPoints(new AddPointsRequest(403L, -30, "B", null, 23L));
        assertEquals(70, teamService.getTeamDetails(23L).totalPoints());
    }

    @Test
    void pointsWithoutTeamAreNotCounted() {
        service.addPoints(new AddPointsRequest(404L, 100, "A", null));
        teamService.createTeam(new TeamRequest(24L, "T", null));
        assertEquals(0, teamService.getTeamDetails(24L).totalPoints());
    }

    @Test
    void unknownTeamIs404() {
        assertThrows(NoSuchElementException.class, () -> teamService.getTeamDetails(999L));
    }
}
