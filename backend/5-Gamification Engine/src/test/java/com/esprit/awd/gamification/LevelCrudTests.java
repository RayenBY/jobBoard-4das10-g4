package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.LevelRequest;
import com.esprit.awd.gamification.model.Level;
import com.esprit.awd.gamification.repository.LevelRepository;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.service.GamificationService;
import com.esprit.awd.gamification.service.LevelService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Lot 6C : CRUD des niveaux. Les niveaux de test (nom "T6C...", seuils >= 9000) sont supprimes apres chaque test. */
@SpringBootTest
@ActiveProfiles("h2")
class LevelCrudTests {

    @Autowired
    private LevelService levelService;
    @Autowired
    private GamificationService service;
    @Autowired
    private LevelRepository levelRepository;
    @Autowired
    private StudentGamificationRepository studentRepository;
    @Autowired
    private StudentBadgeRepository studentBadgeRepository;
    @Autowired
    private PointTransactionRepository transactionRepository;

    @BeforeEach
    @AfterEach
    void clean() {
        studentBadgeRepository.deleteAll();
        transactionRepository.deleteAll();
        studentRepository.deleteAll();
        levelRepository.findAll().stream()
                .filter(l -> l.getName().startsWith("T6C"))
                .forEach(levelRepository::delete);
    }

    private Level baseLevel() {
        return levelRepository.findAll().stream()
                .filter(l -> l.getRequiredPoints() == 0).findFirst().orElseThrow();
    }

    @Test
    void createAndGetLevel() {
        Level created = levelService.createLevel(new LevelRequest("  T6C Top ", 9000));
        Level found = levelService.getLevel(created.getId());
        assertEquals("T6C Top", found.getName());
        assertEquals(9000, found.getRequiredPoints());
    }

    @Test
    void duplicateNameOrThresholdIsRefused() {
        levelService.createLevel(new LevelRequest("T6C A", 9001));
        assertThrows(IllegalStateException.class,
                () -> levelService.createLevel(new LevelRequest("t6c a", 9002)));
        assertThrows(IllegalStateException.class,
                () -> levelService.createLevel(new LevelRequest("T6C B", 9001)));
    }

    @Test
    void updateChangesFieldsAndAllowsOwnNameAndThreshold() {
        Level created = levelService.createLevel(new LevelRequest("T6C Old", 9003));
        Level same = levelService.updateLevel(created.getId(), new LevelRequest("T6C Old", 9003));
        assertEquals(9003, same.getRequiredPoints());
        Level updated = levelService.updateLevel(created.getId(), new LevelRequest("T6C New", 9004));
        assertEquals("T6C New", updated.getName());
        assertEquals(9004, updated.getRequiredPoints());
    }

    @Test
    void updateToAnotherLevelNameOrThresholdIsRefused() {
        levelService.createLevel(new LevelRequest("T6C One", 9005));
        Level two = levelService.createLevel(new LevelRequest("T6C Two", 9006));
        assertThrows(IllegalStateException.class,
                () -> levelService.updateLevel(two.getId(), new LevelRequest("T6C One", 9006)));
        assertThrows(IllegalStateException.class,
                () -> levelService.updateLevel(two.getId(), new LevelRequest("T6C Two", 9005)));
    }

    @Test
    void baseLevelCannotBeDeletedNorChangeThreshold() {
        Level base = baseLevel();
        assertThrows(IllegalStateException.class, () -> levelService.deleteLevel(base.getId()));
        assertThrows(IllegalStateException.class,
                () -> levelService.updateLevel(base.getId(), new LevelRequest(base.getName(), 10)));
        assertEquals(0, levelRepository.findById(base.getId()).orElseThrow().getRequiredPoints());
    }

    @Test
    void unknownLevelIsNotFound() {
        assertThrows(NoSuchElementException.class, () -> levelService.getLevel(999_999L));
        assertThrows(NoSuchElementException.class,
                () -> levelService.updateLevel(999_999L, new LevelRequest("T6C x", 9100)));
        assertThrows(NoSuchElementException.class, () -> levelService.deleteLevel(999_999L));
    }

    @Test
    void deleteLevelRemovesIt() {
        Level created = levelService.createLevel(new LevelRequest("T6C Gone", 9007));
        levelService.deleteLevel(created.getId());
        assertFalse(levelRepository.existsById(created.getId()));
    }

    @Test
    void studentLevelIsRecomputedWhenLevelsChange() {
        service.addPoints(new AddPointsRequest(6101L, 9500, "TEST", null));
        Long before = studentRepository.findByStudentId(6101L).orElseThrow().getCurrentLevelId();

        Level top = levelService.createLevel(new LevelRequest("T6C Summit", 9400));
        assertEquals(top.getId(), studentRepository.findByStudentId(6101L).orElseThrow().getCurrentLevelId());

        levelService.deleteLevel(top.getId());
        assertEquals(before, studentRepository.findByStudentId(6101L).orElseThrow().getCurrentLevelId());
    }
}
