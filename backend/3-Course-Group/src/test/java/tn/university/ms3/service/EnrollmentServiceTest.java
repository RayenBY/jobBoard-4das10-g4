package tn.university.ms3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import feign.FeignException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.client.Ms2HelloClient;
import tn.university.ms3.dto.EnrollmentResponse;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.Enrollment;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.EnrollmentRepository;
import tn.university.ms3.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private Ms2HelloClient ms2HelloClient;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void enrollCreatesActiveEnrollmentAfterProfileVerification() {
        Course course = course(7L);
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course));
        when(enrollmentRepository.existsByCourseIdAndStudentId(7L, 42L)).thenReturn(false);
        when(enrollmentRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Enrollment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EnrollmentResponse response = enrollmentService.enroll(7L, 42L);

        ArgumentCaptor<Enrollment> enrollmentCaptor = ArgumentCaptor.forClass(Enrollment.class);
        verify(enrollmentRepository).saveAndFlush(enrollmentCaptor.capture());
        assertEquals(EnrollmentStatus.ACTIVE, enrollmentCaptor.getValue().getStatus());
        assertEquals(course, enrollmentCaptor.getValue().getCourse());
        assertEquals(42L, enrollmentCaptor.getValue().getStudentId());
        assertEquals(7L, response.courseId());
        assertEquals(42L, response.studentId());
        assertEquals(EnrollmentStatus.ACTIVE, response.status());
        verify(ms2HelloClient).verifyProfile(42L);
    }

    @Test
    void missingCourseReturnsNotFoundBeforeCallingMs2() {
        when(courseRepository.findById(7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> enrollmentService.enroll(7L, 42L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(ms2HelloClient, never()).verifyProfile(42L);
        verify(enrollmentRepository, never()).saveAndFlush(
                org.mockito.ArgumentMatchers.any(Enrollment.class));
    }

    @Test
    void missingProfileReturnsNotFoundWithoutSavingEnrollment() {
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course(7L)));
        when(enrollmentRepository.existsByCourseIdAndStudentId(7L, 42L)).thenReturn(false);
        FeignException notFound = org.mockito.Mockito.mock(FeignException.class);
        when(notFound.status()).thenReturn(404);
        doThrow(notFound).when(ms2HelloClient).verifyProfile(42L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> enrollmentService.enroll(7L, 42L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(enrollmentRepository, never()).saveAndFlush(
                org.mockito.ArgumentMatchers.any(Enrollment.class));
    }

    @Test
    void unavailableMs2ReturnsServiceUnavailableWithoutSavingEnrollment() {
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course(7L)));
        when(enrollmentRepository.existsByCourseIdAndStudentId(7L, 42L)).thenReturn(false);
        FeignException unavailable = org.mockito.Mockito.mock(FeignException.class);
        when(unavailable.status()).thenReturn(503);
        doThrow(unavailable).when(ms2HelloClient).verifyProfile(42L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> enrollmentService.enroll(7L, 42L));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verify(enrollmentRepository, never()).saveAndFlush(
                org.mockito.ArgumentMatchers.any(Enrollment.class));
    }

    @Test
    void forbiddenProfileVerificationIsReturnedAsForbiddenWithoutSavingEnrollment() {
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course(7L)));
        when(enrollmentRepository.existsByCourseIdAndStudentId(7L, 42L)).thenReturn(false);
        FeignException forbidden = org.mockito.Mockito.mock(FeignException.class);
        when(forbidden.status()).thenReturn(403);
        doThrow(forbidden).when(ms2HelloClient).verifyProfile(42L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> enrollmentService.enroll(7L, 42L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(enrollmentRepository, never()).saveAndFlush(
                org.mockito.ArgumentMatchers.any(Enrollment.class));
    }

    @Test
    void existingEnrollmentReturnsConflictRegardlessOfItsStatus() {
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course(7L)));
        when(enrollmentRepository.existsByCourseIdAndStudentId(7L, 42L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> enrollmentService.enroll(7L, 42L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(ms2HelloClient, never()).verifyProfile(42L);
        verify(enrollmentRepository, never()).saveAndFlush(
                org.mockito.ArgumentMatchers.any(Enrollment.class));
    }

    private Course course(Long id) {
        Course course = new Course();
        course.setId(id);
        course.setTitle("Course");
        return course;
    }
}
