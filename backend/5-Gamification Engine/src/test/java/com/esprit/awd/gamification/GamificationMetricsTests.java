package com.esprit.awd.gamification;

import com.esprit.awd.gamification.config.GamificationMetrics;
import com.esprit.awd.gamification.dto.ActionRequest;
import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.model.ActionType;
import com.esprit.awd.gamification.repository.ActionRecordRepository;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import com.esprit.awd.gamification.service.ActionService;
import com.esprit.awd.gamification.service.GamificationService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lot 6E : les jauges Prometheus refletent le contenu de la base. */
@SpringBootTest
@ActiveProfiles("h2")
class GamificationMetricsTests {

    @Autowired
    private GamificationMetrics metrics;
    @Autowired
    private GamificationService service;
    @Autowired
    private ActionService actionService;
    @Autowired
    private StudentGamificationRepository studentRepository;
    @Autowired
    private StudentBadgeRepository studentBadgeRepository;
    @Autowired
    private PointTransactionRepository transactionRepository;
    @Autowired
    private ActionRecordRepository actionRepository;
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

    @Test
    void emptyDatabaseGivesZeroGauges() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        metrics.bindTo(registry);
        assertEquals(0.0, registry.get("gamification.students").gauge().value());
        assertEquals(0.0, registry.get("gamification.points.distributed").gauge().value());
        assertEquals(0.0, registry.get("gamification.badges.awarded").gauge().value());
        assertEquals(0.0, registry.get("gamification.teams").gauge().value());
    }

    @Test
    void gaugesReflectDatabaseContent() {
        service.addPoints(new AddPointsRequest(6201L, 40, "TEST", null, 71L));
        service.addPoints(new AddPointsRequest(6202L, 30, "TEST", null));
        actionService.recordAction(new ActionRequest(6201L, ActionType.PEER_HELP, null, null, null));

        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        metrics.bindTo(registry);

        assertEquals(2.0, registry.get("gamification.students").gauge().value());
        long expectedPoints = studentRepository.findAll().stream().mapToLong(s -> s.getTotalPoints()).sum();
        assertTrue(expectedPoints >= 70);
        assertEquals((double) expectedPoints, registry.get("gamification.points.distributed").gauge().value());
        assertEquals((double) studentBadgeRepository.count(), registry.get("gamification.badges.awarded").gauge().value());
        assertEquals((double) transactionRepository.count(), registry.get("gamification.transactions").gauge().value());
        assertEquals(1.0, registry.get("gamification.teams").gauge().value());
        assertEquals(1.0, registry.get("gamification.actions").tag("type", "PEER_HELP").gauge().value());
        assertEquals(0.0, registry.get("gamification.actions").tag("type", "REGULARITY").gauge().value());
    }
}
