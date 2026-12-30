package tn.university.ms3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import feign.FeignException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tn.university.ms3.client.Ms4ClusteringClient;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.Enrollment;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.EnrollmentRepository;
import tn.university.ms3.repository.GroupGenerationRequestRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ms3-group-generation;DB_CLOSE_DELAY=-1",
        "eureka.client.enabled=false",
        "springdoc.api-docs.enabled=false",
        "ms3.outbox.poll-interval=3600000",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
@AutoConfigureMockMvc
@Transactional
class GroupGenerationIntegrationTest {

    private static final String REQUEST_BODY = """
            {"groupCount":2,"criteria":{"academicLevel":0.4,"skills":0.4,"learningStyle":0.2},"k":2,"algorithm":"KMEANS"}
            """;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private EnrollmentRepository enrollmentRepository;
    @Autowired
    private GroupGenerationRequestRepository requestRepository;

    @MockitoBean
    private Ms4ClusteringClient ms4Client;

    @Test
    void createsRunFromActiveEnrollmentsAndTracksStatusAndAssignmentsForRequester() throws Exception {
        Course course = courseRepository.saveAndFlush(course("Distributed Systems"));
        enrollmentRepository.saveAllAndFlush(List.of(
                enrollment(course, 11L, EnrollmentStatus.ACTIVE),
                enrollment(course, 12L, EnrollmentStatus.ACTIVE),
                enrollment(course, 13L, EnrollmentStatus.ACTIVE),
                enrollment(course, 14L, EnrollmentStatus.DROPPED)));
        when(ms4Client.createRun(any())).thenReturn(
                new Ms4ClusteringClient.RunCreatedResponse("run-accepted", "PENDING"));

        String accepted = mockMvc.perform(post("/api/courses/{courseId}/group-generation-requests", course.getId())
                        .with(tutor("tutor-sub"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_BODY))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.courseId").value(course.getId()))
                .andExpect(jsonPath("$.runId").value("run-accepted"))
                .andReturn().getResponse().getContentAsString();

        var acceptedRequest = new com.fasterxml.jackson.databind.ObjectMapper().readTree(accepted);
        long requestId = acceptedRequest.get("requestId").asLong();
        var local = requestRepository.findById(requestId).orElseThrow();
        assertEquals(course.getId(), local.getCourse().getId());
        assertEquals("run-accepted", local.getRunId());
        assertEquals("tutor-sub", local.getRequestedBy());

        org.mockito.ArgumentCaptor<Ms4ClusteringClient.RunRequest> runRequest =
                org.mockito.ArgumentCaptor.forClass(Ms4ClusteringClient.RunRequest.class);
        verify(ms4Client).createRun(runRequest.capture());
        assertEquals(course.getId(), runRequest.getValue().courseId());
        assertEquals(List.of(11L, 12L, 13L), runRequest.getValue().studentIds());
        assertEquals(2, runRequest.getValue().groupCount());
        assertEquals("KMEANS", runRequest.getValue().algorithm());

        when(ms4Client.getRun("run-accepted")).thenReturn(new Ms4ClusteringClient.RunStatusResponse(
                "run-accepted", course.getId(), "DONE", "KMEANS", 2, 2,
                Map.of("academicLevel", 0.4, "skills", 0.4, "learningStyle", 0.2),
                List.of("academicLevel", "skills"), 0.72, null, null, null));
        mockMvc.perform(get("/api/group-generation-requests/{id}", requestId).with(tutor("tutor-sub")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.runId").value("run-accepted"));

        when(ms4Client.getAssignments("run-accepted")).thenReturn(
                new Ms4ClusteringClient.AssignmentsResponse("run-accepted", "DONE",
                        List.of(new Ms4ClusteringClient.Assignment(11L, 0, 0, 0.1))));
        mockMvc.perform(get("/api/group-generation-requests/{id}/assignments", requestId)
                        .with(tutor("tutor-sub")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignments[0].userId").value(11L))
                .andExpect(jsonPath("$.assignments[0].groupIndex").value(0));

        mockMvc.perform(get("/api/group-generation-requests/{id}", requestId).with(tutor("other-tutor-sub")))
                .andExpect(status().isNotFound());
        verify(ms4Client, times(1)).getRun("run-accepted");
    }

    @Test
    void rejectsCourseWithFewerThanThreeActiveEnrollmentsWithoutCallingMs4() throws Exception {
        Course course = courseRepository.saveAndFlush(course("Small cohort"));
        enrollmentRepository.saveAllAndFlush(List.of(
                enrollment(course, 21L, EnrollmentStatus.ACTIVE),
                enrollment(course, 22L, EnrollmentStatus.DROPPED),
                enrollment(course, 23L, EnrollmentStatus.COMPLETED)));

        mockMvc.perform(post("/api/courses/{courseId}/group-generation-requests", course.getId())
                        .with(tutor("tutor-sub"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_BODY))
                .andExpect(status().isBadRequest());

        verify(ms4Client, never()).createRun(any());
        assertEquals(0, requestRepository.count());
    }

    @Test
    void returnsServiceUnavailableWhenMs4CannotAcceptRun() throws Exception {
        Course course = courseRepository.saveAndFlush(course("Available cohort"));
        enrollmentRepository.saveAllAndFlush(List.of(
                enrollment(course, 31L, EnrollmentStatus.ACTIVE),
                enrollment(course, 32L, EnrollmentStatus.ACTIVE),
                enrollment(course, 33L, EnrollmentStatus.ACTIVE)));
        FeignException unavailable = org.mockito.Mockito.mock(FeignException.class);
        when(unavailable.status()).thenReturn(503);
        when(ms4Client.createRun(any())).thenThrow(unavailable);

        mockMvc.perform(post("/api/courses/{courseId}/group-generation-requests", course.getId())
                        .with(tutor("tutor-sub"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_BODY))
                .andExpect(status().isServiceUnavailable());

        assertEquals(0, requestRepository.count());
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor tutor(String subject) {
        return jwt().jwt(token -> token.subject(subject))
                .authorities(new SimpleGrantedAuthority("ROLE_TUTOR"));
    }

    private Course course(String title) {
        Course course = new Course();
        course.setTitle(title);
        course.setTutorId(900L);
        return course;
    }

    private Enrollment enrollment(Course course, Long studentId, EnrollmentStatus status) {
        Enrollment enrollment = new Enrollment();
        enrollment.setCourse(course);
        enrollment.setStudentId(studentId);
        enrollment.setStatus(status);
        return enrollment;
    }
}
