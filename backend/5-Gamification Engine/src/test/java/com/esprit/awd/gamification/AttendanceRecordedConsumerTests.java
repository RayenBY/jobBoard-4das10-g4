package com.esprit.awd.gamification;

import com.esprit.awd.gamification.consumer.AttendanceRecordedConsumer;
import com.esprit.awd.gamification.event.AttendanceRecordedEvent;
import com.esprit.awd.gamification.model.ActionType;
import com.esprit.awd.gamification.repository.ActionRecordRepository;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import com.esprit.awd.gamification.service.GamificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** On appelle directement le consommateur : aucun RabbitMQ necessaire. */
@SpringBootTest
@ActiveProfiles("h2")
class AttendanceRecordedConsumerTests {

    @Autowired
    private AttendanceRecordedConsumer consumer;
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

    private static AttendanceRecordedEvent present(Object session, Long user) {
        return new AttendanceRecordedEvent(null, session, user, true, null);
    }

    @Test
    void presenceGivesRegularityPoints() {
        consumer.onAttendanceRecorded(present(1, 3001L));
        assertEquals(10, service.getProfile(3001L).totalPoints());
        assertEquals(1, actionRepository.countByStudentIdAndActionType(3001L, ActionType.REGULARITY));
    }

    @Test
    void sameSessionAndUserIsCountedOnce() {
        consumer.onAttendanceRecorded(present(2, 3002L));
        consumer.onAttendanceRecorded(present(2, 3002L));
        assertEquals(10, service.getProfile(3002L).totalPoints());
    }

    @Test
    void differentSessionsAccumulateAndUnlockTheRegularityBadge() {
        for (int session = 1; session <= 5; session++) {
            consumer.onAttendanceRecorded(present(session, 3003L));
        }
        var profile = service.getProfile(3003L);
        assertEquals(50, profile.totalPoints());
        assertTrue(profile.badges().stream().anyMatch(b -> "Regularite".equals(b.getName())));
    }

    @Test
    void explicitEventIdIsUsedForIdempotence() {
        consumer.onAttendanceRecorded(new AttendanceRecordedEvent("att-1", 9, 3004L, true, null));
        consumer.onAttendanceRecorded(new AttendanceRecordedEvent("att-1", 10, 3004L, true, null));
        assertEquals(10, service.getProfile(3004L).totalPoints());
    }

    @Test
    void absenceChangesNothing() {
        consumer.onAttendanceRecorded(new AttendanceRecordedEvent(null, 3, 3005L, false, null));
        assertTrue(studentRepository.findByStudentId(3005L).isEmpty());
        assertEquals(0, actionRepository.count());
    }

    @Test
    void teamIdCountsPointsForTheTeam() {
        consumer.onAttendanceRecorded(new AttendanceRecordedEvent(null, 4, 3006L, true, 92L));
        assertEquals(10, transactionRepository.sumPointsByTeamId(92L));
    }

    @Test
    void incompleteMessagesAreRejectedWithoutRequeue() {
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onAttendanceRecorded(new AttendanceRecordedEvent(null, 1, null, true, null)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onAttendanceRecorded(new AttendanceRecordedEvent(null, null, 3007L, true, null)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onAttendanceRecorded(new AttendanceRecordedEvent(null, 1, 3007L, null, null)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onAttendanceRecorded(new AttendanceRecordedEvent(null, 1, 0L, true, null)));
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.onAttendanceRecorded(null));
    }
}
