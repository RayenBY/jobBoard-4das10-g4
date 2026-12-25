package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.CreateBadgeRequest;
import com.esprit.awd.gamification.dto.EarnedBadgeResponse;
import com.esprit.awd.gamification.dto.LeaderboardEntry;
import com.esprit.awd.gamification.dto.PagedResponse;
import com.esprit.awd.gamification.dto.StudentLevelResponse;
import com.esprit.awd.gamification.dto.StudentProfileResponse;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.PointTransaction;
import com.esprit.awd.gamification.model.StudentBadge;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.service.GamificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;



import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import org.junit.jupiter.api.BeforeEach;
// Profil "h2" : les tests n'ont pas besoin de PostgreSQL.
// Chaque test utilise ses propres studentId (la base est partagee entre les tests de cette classe).
@SpringBootTest
@ActiveProfiles("h2")
class GamificationServiceApplicationTests {

    @Autowired
    private StudentGamificationRepository studentGamificationRepository;

    @Autowired
    private GamificationService service;

    @Autowired
    private PointTransactionRepository transactionRepository;

    @Autowired
    private StudentBadgeRepository studentBadgeRepository;

    @BeforeEach
    void cleanDatabase() {
        studentBadgeRepository.deleteAll();
        transactionRepository.deleteAll();
        studentGamificationRepository.deleteAll();
    }

    @Test
    void contextLoads() {
    }

    @Test
    void addPointsUpdatesLevelAndAwardsBadges() {
        StudentProfileResponse profile = service.addPoints(new AddPointsRequest(42L, 120, "TEST", null));

        assertEquals(120, profile.totalPoints());
        assertNotNull(profile.level());
        assertEquals("Apprentice", profile.level().getName());
        // First Steps (10), Explorer (50), Champion (100)
        assertEquals(3, profile.badges().size());
    }

    @Test
    void sameEventIdIsAppliedOnlyOnce() {
        service.addPoints(new AddPointsRequest(43L, 30, "COURSE_COMPLETED", "evt-1"));
        StudentProfileResponse profile = service.addPoints(new AddPointsRequest(43L, 30, "COURSE_COMPLETED", "evt-1"));

        assertEquals(30, profile.totalPoints());
    }

    // ------------------------------------------------------------ retrait de points

    @Test
    void withdrawalReducesPointsAndLevelButKeepsBadges() {
        service.addPoints(new AddPointsRequest(50L, 120, "BONUS", null));
        StudentProfileResponse profile = service.addPoints(new AddPointsRequest(50L, -30, "PENALTY", null));

        assertEquals(90, profile.totalPoints());
        assertEquals("Beginner", profile.level().getName());
        // Les badges deja obtenus ne sont pas retires.
        assertEquals(3, profile.badges().size());
    }

    @Test
    void withdrawalBelowZeroIsRefused() {
        service.addPoints(new AddPointsRequest(51L, 20, "BONUS", null));

        assertThrows(IllegalStateException.class,
                () -> service.addPoints(new AddPointsRequest(51L, -21, "PENALTY", null)));
        assertEquals(20, service.getPoints(51L).totalPoints());
    }

    @Test
    void withdrawalForUnknownStudentIsRefused() {
        assertThrows(IllegalStateException.class,
                () -> service.addPoints(new AddPointsRequest(52L, -5, "PENALTY", null)));
        assertThrows(NoSuchElementException.class, () -> service.getPoints(52L));
    }

    @Test
    void zeroPointsIsRefused() {
        assertThrows(InvalidRequestException.class,
                () -> service.addPoints(new AddPointsRequest(53L, 0, "NOTHING", null)));
    }

    // ------------------------------------------------------------ points, niveau, badges

    @Test
    void levelProgressIsComputed() {
        service.addPoints(new AddPointsRequest(54L, 120, "TEST", null));

        StudentLevelResponse level = service.getLevel(54L);

        assertEquals("Apprentice", level.level().getName());
        assertEquals("Expert", level.nextLevel().getName());
        assertEquals(180, level.pointsToNextLevel());
        assertEquals(10, level.progressPercent());
    }

    @Test
    void topLevelHasNoNextLevel() {
        service.addPoints(new AddPointsRequest(55L, 700, "TEST", null));

        StudentLevelResponse level = service.getLevel(55L);

        assertEquals("Master", level.level().getName());
        assertNull(level.nextLevel());
        assertNull(level.pointsToNextLevel());
        assertEquals(100, level.progressPercent());
    }

    @Test
    void earnedBadgesAreListedWithDate() {
        service.addPoints(new AddPointsRequest(56L, 60, "TEST", null));

        List<EarnedBadgeResponse> badges = service.getBadges(56L);

        // First Steps (10) et Explorer (50)
        assertEquals(2, badges.size());
        assertNotNull(badges.get(0).earnedAt());
    }

    @Test
    void unknownStudentIsNotFound() {
        assertThrows(NoSuchElementException.class, () -> service.getLevel(9990L));
        assertThrows(NoSuchElementException.class, () -> service.getBadges(9990L));
        assertThrows(NoSuchElementException.class, () -> service.getTransactions(9990L, 0, 10));
    }

    // ------------------------------------------------------------ creation de badge

    @Test
    void createdBadgeIsAwardedToStudentsWhoAlreadyQualify() {
        service.addPoints(new AddPointsRequest(60L, 200, "TEST", null));

        service.createBadge(new CreateBadgeRequest("Veteran", "Atteindre 150 points", "POINTS>=150"));

        boolean hasVeteran = service.getBadges(60L).stream().anyMatch(b -> "Veteran".equals(b.name()));
        assertTrue(hasVeteran);
    }

    @Test
    void createBadgeRejectsInvalidConditionAndDuplicates() {
        assertThrows(InvalidRequestException.class,
                () -> service.createBadge(new CreateBadgeRequest("Bad", "x", "N'IMPORTE QUOI")));

        service.createBadge(new CreateBadgeRequest("Unique One", "x", "POINTS>=900"));
        assertThrows(IllegalStateException.class,
                () -> service.createBadge(new CreateBadgeRequest("unique one", "x", "POINTS>=900")));
    }

    // ------------------------------------------------------------ pagination et classement

    @Test
    void transactionsArePaginated() {
        for (int i = 1; i <= 5; i++) {
            service.addPoints(new AddPointsRequest(61L, 1, "STEP-" + i, null));
        }

        PagedResponse<PointTransaction> first = service.getTransactions(61L, 0, 2);
        PagedResponse<PointTransaction> last = service.getTransactions(61L, 2, 2);

        assertEquals(5, first.totalElements());
        assertEquals(3, first.totalPages());
        assertEquals(2, first.content().size());
        assertEquals(1, last.content().size());
        // Du plus recent au plus ancien
        assertEquals("STEP-5", first.content().get(0).getReason());
    }

    @Test
    void invalidPaginationIsRefused() {
        service.addPoints(new AddPointsRequest(62L, 5, "TEST", null));

        assertThrows(InvalidRequestException.class, () -> service.getTransactions(62L, -1, 10));
        assertThrows(InvalidRequestException.class, () -> service.getTransactions(62L, 0, 0));
        assertThrows(InvalidRequestException.class, () -> service.getTransactions(62L, 0, 101));
    }

    @Test
    void leaderboardRespectsLimitAndOrder() {
        service.addPoints(new AddPointsRequest(80L, 500, "TEST", null));
        service.addPoints(new AddPointsRequest(81L, 400, "TEST", null));

        List<LeaderboardEntry> top2 = service.getLeaderboard(2);

        assertEquals(2, top2.size());
        assertEquals(80L, top2.get(0).studentId());
        assertEquals(81L, top2.get(1).studentId());
        assertThrows(InvalidRequestException.class, () -> service.getLeaderboard(0));
        assertThrows(InvalidRequestException.class, () -> service.getLeaderboard(101));
    }

    // ------------------------------------------------------------ contraintes d'unicite

    @Test
    void blankEventIdIsTreatedAsNoEventId() {
        service.addPoints(new AddPointsRequest(63L, 10, "TEST", ""));
        StudentProfileResponse profile = service.addPoints(new AddPointsRequest(63L, 10, "TEST", "  "));

        assertEquals(20, profile.totalPoints());
    }

    @Test
    void databaseRejectsDuplicateEventId() {
        transactionRepository.saveAndFlush(new PointTransaction(70L, 5, "TEST", "dup-evt"));

        assertThrows(DataIntegrityViolationException.class,
                () -> transactionRepository.saveAndFlush(new PointTransaction(70L, 5, "TEST", "dup-evt")));
    }

    @Test
    void databaseRejectsSameBadgeTwiceForOneStudent() {
        studentBadgeRepository.saveAndFlush(new StudentBadge(71L, 1L));

        assertThrows(DataIntegrityViolationException.class,
                () -> studentBadgeRepository.saveAndFlush(new StudentBadge(71L, 1L)));
    }
}
