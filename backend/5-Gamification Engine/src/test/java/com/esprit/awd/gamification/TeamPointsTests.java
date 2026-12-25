package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.PointTransaction;
import com.esprit.awd.gamification.model.Team;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import com.esprit.awd.gamification.service.GamificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("h2")
class TeamPointsTests {

    @Autowired
    private GamificationService service;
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

    private PointTransaction lastTransaction(Long studentId) {
        return transactionRepository.findByStudentId(studentId, PageRequest.of(0, 10)).getContent().get(0);
    }

    @Test
    void pointsWithoutTeamKeepNullTeam() {
        service.addPoints(new AddPointsRequest(300L, 10, "TEST", null));
        assertNull(lastTransaction(300L).getTeamId());
        assertEquals(0, teamRepository.count());
    }

    @Test
    void unknownTeamIsCreatedAutomatically() {
        service.addPoints(new AddPointsRequest(301L, 10, "TEST", null, 9L));
        Team team = teamRepository.findById(9L).orElseThrow();
        assertEquals("Equipe 9", team.getName());
        assertEquals(9L, lastTransaction(301L).getTeamId());
    }

    @Test
    void existingTeamIsNotOverwritten() {
        teamRepository.save(new Team(10L, "Les Aigles", "eagle.png"));
        service.addPoints(new AddPointsRequest(302L, 10, "TEST", null, 10L));
        assertEquals("Les Aigles", teamRepository.findById(10L).orElseThrow().getName());
        assertEquals(1, teamRepository.count());
    }

    @Test
    void invalidTeamIdIsRefused() {
        assertThrows(InvalidRequestException.class,
                () -> service.addPoints(new AddPointsRequest(303L, 10, "TEST", null, 0L)));
        assertThrows(InvalidRequestException.class,
                () -> service.addPoints(new AddPointsRequest(303L, 10, "TEST", null, -2L)));
    }

    @Test
    void refusedWithdrawalDoesNotCreateTeam() {
        assertThrows(IllegalStateException.class,
                () -> service.addPoints(new AddPointsRequest(304L, -5, "TEST", null, 11L)));
        assertTrue(teamRepository.findById(11L).isEmpty());
    }
}
