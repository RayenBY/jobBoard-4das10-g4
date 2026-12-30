package tn.university.ms3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDateTime;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.client.Ms2HelloClient;
import tn.university.ms3.dto.EnrollmentResponse;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.Enrollment;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.entity.OutboxEvent;
import tn.university.ms3.entity.OutboxEventStatus;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.EnrollmentRepository;
import tn.university.ms3.repository.OutboxEventRepository;

@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({EnrollmentService.class, EnrollmentCompletionIntegrationTest.TestConfig.class})
class EnrollmentCompletionIntegrationTest {

    @Autowired private EnrollmentService enrollmentService;
    @Autowired private CourseRepository courseRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;

    @MockitoSpyBean
    private OutboxEventRepository outboxEventRepositorySpy;

    @MockitoBean
    private Ms2HelloClient ms2HelloClient;

    @Test
    void completesActiveEnrollmentAndPersistsMatchingOutboxEvent() {
        Enrollment enrollment = saveEnrollment(EnrollmentStatus.ACTIVE);

        EnrollmentResponse response = enrollmentService.complete(enrollment.getId());

        Enrollment saved = enrollmentRepository.findById(enrollment.getId()).orElseThrow();
        OutboxEvent outbox = outboxEventRepository.findAll().get(0);
        assertEquals(EnrollmentStatus.COMPLETED, response.status());
        assertNotNull(response.completedAt());
        assertEquals(EnrollmentStatus.COMPLETED, saved.getStatus());
        assertTrue(Duration.between(response.completedAt(), saved.getCompletedAt()).abs()
                        .compareTo(Duration.ofNanos(1_000)) <= 0,
                "Persisted completedAt should match within the TIMESTAMP(6) precision of one microsecond");
        assertEquals(OutboxEventStatus.PENDING, outbox.getStatus());
        assertEquals("CourseCompleted", outbox.getEventType());
        assertNotNull(outbox.getEventId());
        assertEquals(0, outbox.getAttemptCount());
        assertEquals(enrollment.getId(), jsonLong(outbox.getPayload(), "enrollmentId"));
        assertEquals(enrollment.getCourse().getId(), jsonLong(outbox.getPayload(), "courseId"));
        assertEquals(42L, jsonLong(outbox.getPayload(), "studentId"));
        assertEquals(outbox.getEventId(), jsonString(outbox.getPayload(), "eventId"));
        assertNotNull(jsonString(outbox.getPayload(), "occurredAt"));
    }

    @Test
    void missingEnrollmentReturnsNotFoundWithoutOutboxEvent() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> enrollmentService.complete(999L));
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals(0, outboxEventRepository.count());
    }

    @Test
    void completedAndDroppedEnrollmentsReturnConflictWithoutOutboxEvent() {
        Enrollment completed = saveEnrollment(EnrollmentStatus.COMPLETED);
        Enrollment dropped = saveEnrollment(EnrollmentStatus.DROPPED);

        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> enrollmentService.complete(completed.getId())).getStatusCode());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> enrollmentService.complete(dropped.getId())).getStatusCode());
        assertEquals(0, outboxEventRepository.count());
    }

    @Test
    void outboxInsertFailureRollsBackEnrollmentCompletion() {
        Enrollment enrollment = saveEnrollment(EnrollmentStatus.ACTIVE);
        doThrow(new IllegalStateException("outbox write failed"))
                .when(outboxEventRepositorySpy).save(any(OutboxEvent.class));

        assertThrows(IllegalStateException.class,
                () -> enrollmentService.complete(enrollment.getId()));

        assertEquals(EnrollmentStatus.ACTIVE,
                enrollmentRepository.findById(enrollment.getId()).orElseThrow().getStatus());
        assertEquals(0, outboxEventRepository.count());
    }

    private Enrollment saveEnrollment(EnrollmentStatus status) {
        Course course = new Course();
        course.setTitle("Completion test course");
        course = courseRepository.saveAndFlush(course);
        Enrollment enrollment = new Enrollment();
        enrollment.setCourse(course);
        enrollment.setStudentId(42L);
        enrollment.setStatus(status);
        if (status == EnrollmentStatus.COMPLETED) {
            enrollment.setCompletedAt(LocalDateTime.now());
        }
        return enrollmentRepository.saveAndFlush(enrollment);
    }

    private Long jsonLong(String json, String field) {
        try {
            return new ObjectMapper().readTree(json).get(field).asLong();
        } catch (Exception exception) {
            throw new AssertionError(exception);
        }
    }

    private String jsonString(String json, String field) {
        try {
            return new ObjectMapper().readTree(json).get(field).asText();
        } catch (Exception exception) {
            throw new AssertionError(exception);
        }
    }

    @TestConfiguration
    static class TestConfig {
        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper().registerModule(new JavaTimeModule());
        }
    }
}
