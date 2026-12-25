package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.TeamLeaderboardEntry;
import com.esprit.awd.gamification.dto.TeamRequest;
import com.esprit.awd.gamification.exception.InvalidRequestException;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("h2")
class TeamLeaderboardTests {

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
    void emptyLeaderboardWhenNoTeam() {
        assertTrue(teamService.getLeaderboard(10).isEmpty());
    }

    @Test
    void teamsAreRankedByPoints() {
        service.addPoints(new AddPointsRequest(500L, 120, "A", null, 31L));
        service.addPoints(new AddPointsRequest(501L, 80, "B", null, 31L));
        service.addPoints(new AddPointsRequest(502L, 350, "C", null, 32L));
        service.addPoints(new AddPointsRequest(503L, 10, "D", null, 33L));

        List<TeamLeaderboardEntry> board = teamService.getLeaderboard(10);
        assertEquals(3, board.size());
        assertEquals(32L, board.get(0).teamId());
        assertEquals(1, board.get(0).rank());
        assertEquals(350, board.get(0).totalPoints());
        assertEquals("Expert", board.get(0).levelName());
        assertEquals(31L, board.get(1).teamId());
        assertEquals(200, board.get(1).totalPoints());
        assertEquals(3, board.get(2).rank());
    }

    @Test
    void limitIsRespected() {
        service.addPoints(new AddPointsRequest(510L, 30, "A", null, 41L));
        service.addPoints(new AddPointsRequest(511L, 20, "B", null, 42L));
        service.addPoints(new AddPointsRequest(512L, 10, "C", null, 43L));
        List<TeamLeaderboardEntry> board = teamService.getLeaderboard(2);
        assertEquals(2, board.size());
        assertEquals(41L, board.get(0).teamId());
        assertEquals(42L, board.get(1).teamId());
    }

    @Test
    void zeroPointTeamsAreListedLastAndTiesUseId() {
        teamService.createTeam(new TeamRequest(52L, "B", null));
        teamService.createTeam(new TeamRequest(51L, "A", null));
        service.addPoints(new AddPointsRequest(520L, 5, "X", null, 53L));
        List<TeamLeaderboardEntry> board = teamService.getLeaderboard(10);
        assertEquals(53L, board.get(0).teamId());
        assertEquals(51L, board.get(1).teamId());
        assertEquals(52L, board.get(2).teamId());
        assertEquals(0, board.get(2).totalPoints());
    }

    @Test
    void invalidLimitIsRefused() {
        assertThrows(InvalidRequestException.class, () -> teamService.getLeaderboard(0));
        assertThrows(InvalidRequestException.class, () -> teamService.getLeaderboard(101));
    }
}
