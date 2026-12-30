package tn.university.ms3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.client.Ms4ClusteringClient;
import tn.university.ms3.dto.GroupGenerationRequestBody;
import tn.university.ms3.entity.ClusteringAlgorithm;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.Enrollment;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.entity.GroupGenerationRequest;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.EnrollmentRepository;
import tn.university.ms3.repository.GroupGenerationRequestRepository;

@ExtendWith(MockitoExtension.class)
class GroupGenerationServiceTest {

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private GroupGenerationRequestRepository requestRepository;
    @Mock
    private Ms4ClusteringClient ms4Client;
    @InjectMocks
    private GroupGenerationService service;

    @Test
    void sendsOnlyActiveEnrollmentIdsAndPersistsTheAcceptedRun() {
        Course course = course(7L);
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course));
        when(enrollmentRepository.findByCourseIdAndStatus(7L, EnrollmentStatus.ACTIVE))
                .thenReturn(List.of(enrollment(101L), enrollment(102L), enrollment(103L)));
        when(ms4Client.createRun(any())).thenReturn(
                new Ms4ClusteringClient.RunCreatedResponse("run-7", "PENDING"));
        when(requestRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(7L, request(), "tutor-sub");

        assertEquals(7L, response.courseId());
        assertEquals("run-7", response.runId());
        assertEquals("PENDING", response.status());
        ArgumentCaptor<Ms4ClusteringClient.RunRequest> requestCaptor =
                ArgumentCaptor.forClass(Ms4ClusteringClient.RunRequest.class);
        verify(ms4Client).createRun(requestCaptor.capture());
        assertEquals(List.of(101L, 102L, 103L), requestCaptor.getValue().studentIds());
        assertEquals(7L, requestCaptor.getValue().courseId());
        assertEquals(2, requestCaptor.getValue().groupCount());
        ArgumentCaptor<GroupGenerationRequest> persistedCaptor =
                ArgumentCaptor.forClass(GroupGenerationRequest.class);
        verify(requestRepository).saveAndFlush(persistedCaptor.capture());
        assertEquals(course, persistedCaptor.getValue().getCourse());
        assertEquals("run-7", persistedCaptor.getValue().getRunId());
        assertEquals("tutor-sub", persistedCaptor.getValue().getRequestedBy());
    }

    @Test
    void rejectsDuplicateActiveStudentIdsBeforeCallingMs4() {
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course(7L)));
        when(enrollmentRepository.findByCourseIdAndStatus(7L, EnrollmentStatus.ACTIVE))
                .thenReturn(List.of(enrollment(101L), enrollment(101L), enrollment(103L)));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.create(7L, request(), "tutor-sub"));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(ms4Client, never()).createRun(any());
    }

    @Test
    void reportsUnavailableWhenLocalTrackingCannotBePersistedAfterMs4Acceptance() {
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course(7L)));
        when(enrollmentRepository.findByCourseIdAndStatus(7L, EnrollmentStatus.ACTIVE))
                .thenReturn(List.of(enrollment(101L), enrollment(102L), enrollment(103L)));
        when(ms4Client.createRun(any())).thenReturn(
                new Ms4ClusteringClient.RunCreatedResponse("run-7", "PENDING"));
        when(requestRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("test failure"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.create(7L, request(), "tutor-sub"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
    }

    private static GroupGenerationRequestBody request() {
        return new GroupGenerationRequestBody(2,
                Map.of("academicLevel", 0.4, "skills", 0.4, "learningStyle", 0.2),
                2, ClusteringAlgorithm.KMEANS);
    }

    private static Course course(Long id) {
        Course course = new Course();
        course.setId(id);
        return course;
    }

    private static Enrollment enrollment(Long studentId) {
        Enrollment enrollment = new Enrollment();
        enrollment.setStudentId(studentId);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        return enrollment;
    }
}
