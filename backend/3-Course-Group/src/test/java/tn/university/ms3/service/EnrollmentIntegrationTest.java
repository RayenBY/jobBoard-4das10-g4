package tn.university.ms3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.client.Ms2HelloClient;
import tn.university.ms3.dto.EnrollmentResponse;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.Enrollment;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.EnrollmentRepository;

@DataJpaTest
@Import({EnrollmentService.class, EnrollmentIntegrationTest.TestConfig.class})
class EnrollmentIntegrationTest {

    @Autowired
    private EnrollmentService enrollmentService;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @MockitoBean
    private Ms2HelloClient ms2HelloClient;

    @Test
    void successfulEnrollmentPersistsStatusAndEntityDefaults() {
        Course course = saveCourse("Course for successful enrollment");
        doNothing().when(ms2HelloClient).verifyProfile(42L);

        EnrollmentResponse response = enrollmentService.enroll(course.getId(), 42L);

        assertNotNull(response.id());
        assertEquals(course.getId(), response.courseId());
        assertEquals(42L, response.studentId());
        assertEquals(EnrollmentStatus.ACTIVE, response.status());
        assertEquals(0.0, response.progress());
        assertNotNull(response.enrolledAt());
        assertEquals(1, enrollmentRepository.findByCourseId(course.getId()).size());
    }

    @Test
    void anyExistingEnrollmentStatusConflictsAndUniquePairIsKept() {
        Course course = saveCourse("Course with previous enrollment");
        Enrollment dropped = new Enrollment();
        dropped.setCourse(course);
        dropped.setStudentId(42L);
        dropped.setStatus(EnrollmentStatus.DROPPED);
        enrollmentRepository.saveAndFlush(dropped);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> enrollmentService.enroll(course.getId(), 42L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(1, enrollmentRepository.findByCourseId(course.getId()).size());
        verify(ms2HelloClient, never()).verifyProfile(42L);
    }

    @Test
    void ms2FailureLeavesDatabaseUnchanged() {
        Course course = saveCourse("Course with unverified profile");
        org.mockito.Mockito.doThrow(org.mockito.Mockito.mock(feign.FeignException.class))
                .when(ms2HelloClient).verifyProfile(99L);

        assertThrows(ResponseStatusException.class, () -> enrollmentService.enroll(course.getId(), 99L));

        assertEquals(0, enrollmentRepository.findByCourseId(course.getId()).size());
    }

    private Course saveCourse(String title) {
        Course course = new Course();
        course.setTitle(title);
        return courseRepository.saveAndFlush(course);
    }

    @TestConfiguration
    static class TestConfig {
        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper().findAndRegisterModules();
        }
    }
}
