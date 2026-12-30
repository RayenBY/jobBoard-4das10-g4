package tn.university.ms3.service;

import feign.FeignException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.client.Ms2HelloClient;
import tn.university.ms3.client.Ms2FeignExceptionMapper;
import tn.university.ms3.dto.EnrollmentResponse;
import tn.university.ms3.event.CourseCompletedEvent;
import tn.university.ms3.entity.Enrollment;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.entity.OutboxEvent;
import tn.university.ms3.entity.OutboxEventStatus;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.EnrollmentRepository;
import tn.university.ms3.repository.OutboxEventRepository;
import tn.university.ms3.security.CurrentUser;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class EnrollmentService {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final Ms2HelloClient ms2HelloClient;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public EnrollmentService(CourseRepository courseRepository,
                             EnrollmentRepository enrollmentRepository,
                             Ms2HelloClient ms2HelloClient,
                             OutboxEventRepository outboxEventRepository,
                             ObjectMapper objectMapper) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.ms2HelloClient = ms2HelloClient;
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public EnrollmentResponse complete(Long enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findForCompletionById(enrollmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enrollment not found"));

        CurrentUser.requireCourseOwner(enrollment.getCourse());
        if (enrollment.getStatus() == EnrollmentStatus.COMPLETED
                || enrollment.getStatus() == EnrollmentStatus.DROPPED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Enrollment cannot be completed from status " + enrollment.getStatus());
        }
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Enrollment is not active");
        }

        LocalDateTime completedAt = LocalDateTime.now();
        String eventId = UUID.randomUUID().toString();
        CourseCompletedEvent event = new CourseCompletedEvent(
                eventId, completedAt, enrollment.getId(), enrollment.getCourse().getId(), enrollment.getStudentId());
        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize CourseCompleted event", exception);
        }

        enrollment.setStatus(EnrollmentStatus.COMPLETED);
        enrollment.setCompletedAt(completedAt);

        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setEventId(eventId);
        outboxEvent.setEventType("CourseCompleted");
        outboxEvent.setPayload(payload);
        outboxEvent.setStatus(OutboxEventStatus.PENDING);
        outboxEvent.setCreatedAt(completedAt);
        outboxEvent.setNextAttemptAt(completedAt);
        outboxEventRepository.save(outboxEvent);

        return toResponse(enrollment);
    }

    @Transactional
    public EnrollmentResponse enroll(Long courseId, Long studentId) {
        var course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));

        requireOwnProfileForStudents(studentId);
        if (enrollmentRepository.existsByCourseIdAndStudentId(courseId, studentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Student is already enrolled in this course");
        }

        verifyProfile(studentId);

        Enrollment enrollment = new Enrollment();
        enrollment.setCourse(course);
        enrollment.setStudentId(studentId);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);

        try {
            Enrollment saved = enrollmentRepository.saveAndFlush(enrollment);
            return toResponse(saved);
        } catch (DataIntegrityViolationException exception) {
            // The unique course/student constraint also protects simultaneous requests.
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Student is already enrolled in this course", exception);
        }
    }

    /** The tutor of the course or an admin sees every enrollment. A student only sees their own. */
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> findByCourse(Long courseId) {
        var course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));
        List<Enrollment> enrollments = enrollmentRepository.findByCourseId(courseId);

        if (CurrentUser.isStudentOnly()) {
            Long myProfileId = findMyProfileId();
            return enrollments.stream()
                    .filter(enrollment -> enrollment.getStudentId().equals(myProfileId))
                    .map(this::toResponse)
                    .toList();
        }
        CurrentUser.requireCourseOwner(course);
        return enrollments.stream().map(this::toResponse).toList();
    }

    /** Profile of the caller in MS2, or null when this account has not created it yet. */
    private Long findMyProfileId() {
        try {
            return ms2HelloClient.getMyProfile().id();
        } catch (FeignException exception) {
            if (exception.status() == HttpStatus.NOT_FOUND.value()) {
                return null;
            }
            throw Ms2FeignExceptionMapper.toResponseStatusException(exception, "Student profile not found");
        }
    }

    /** A student may only enroll themselves. A tutor or an admin may enroll any student. */
    private void requireOwnProfileForStudents(Long studentId) {
        if (!CurrentUser.isStudentOnly()) {
            return;
        }
        Long myProfileId;
        try {
            myProfileId = ms2HelloClient.getMyProfile().id();
        } catch (FeignException exception) {
            throw Ms2FeignExceptionMapper.toResponseStatusException(
                    exception, "This account has no student profile in MS2");
        }
        if (!studentId.equals(myProfileId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A student can only enroll themselves");
        }
    }

    private void verifyProfile(Long studentId) {
        try {
            ms2HelloClient.verifyProfile(studentId);
        } catch (FeignException exception) {
            throw Ms2FeignExceptionMapper.toResponseStatusException(
                    exception, "Student profile not found: " + studentId);
        }
    }

    private EnrollmentResponse toResponse(Enrollment enrollment) {
        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getCourse().getId(),
                enrollment.getStudentId(),
                enrollment.getProgress(),
                enrollment.getStatus(),
                enrollment.getEnrolledAt(),
                enrollment.getCompletedAt());
    }
}
