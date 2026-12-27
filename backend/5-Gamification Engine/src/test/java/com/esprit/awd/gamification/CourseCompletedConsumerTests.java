package com.esprit.awd.gamification;

import com.esprit.awd.gamification.consumer.CourseCompletedConsumer;
import com.esprit.awd.gamification.event.CourseCompletedEvent;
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
class CourseCompletedConsumerTests {

    @Autowired
    private CourseCompletedConsumer consumer;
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

    @Test
    void courseCompletedAddsPointsLevelAndBadges() {
        consumer.onCourseCompleted(new CourseCompletedEvent("cc-1", 2001L, 10L, null));
        var profile = service.getProfile(2001L);
        assertEquals(50, profile.totalPoints());
        assertTrue(profile.badges().stream().anyMatch(b -> "Explorer".equals(b.getName())));
        assertEquals("COURSE_COMPLETED",
                transactionRepository.findByStudentIdOrderByCreatedAtDesc(2001L).get(0).getReason());
    }

    @Test
    void sameEventIdIsAppliedOnlyOnce() {
        consumer.onCourseCompleted(new CourseCompletedEvent("cc-2", 2002L, 10L, null));
        consumer.onCourseCompleted(new CourseCompletedEvent("cc-2", 2002L, 10L, null));
        assertEquals(50, service.getProfile(2002L).totalPoints());
    }

    @Test
    void differentCoursesAccumulate() {
        consumer.onCourseCompleted(new CourseCompletedEvent("cc-3a", 2003L, 10L, null));
        consumer.onCourseCompleted(new CourseCompletedEvent("cc-3b", 2003L, 11L, null));
        assertEquals(100, service.getProfile(2003L).totalPoints());
        assertEquals("Apprentice", service.getProfile(2003L).level().getName());
    }

    @Test
    void teamIdCountsPointsForTheTeam() {
        consumer.onCourseCompleted(new CourseCompletedEvent("cc-4", 2004L, 10L, 91L));
        assertTrue(teamRepository.existsById(91L));
        assertEquals(50, transactionRepository.sumPointsByTeamId(91L));
    }

    @Test
    void incompleteMessagesAreRejectedWithoutRequeue() {
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onCourseCompleted(new CourseCompletedEvent(null, 2005L, 10L, null)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onCourseCompleted(new CourseCompletedEvent("cc-5", null, 10L, null)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onCourseCompleted(new CourseCompletedEvent("cc-6", 0L, 10L, null)));
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.onCourseCompleted(null));
    }

    @Test
    void invalidTeamIdIsRejectedWithoutRequeue() {
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onCourseCompleted(new CourseCompletedEvent("cc-7", 2007L, 10L, -3L)));
        assertTrue(studentRepository.findByStudentId(2007L).isEmpty());
    }
}
