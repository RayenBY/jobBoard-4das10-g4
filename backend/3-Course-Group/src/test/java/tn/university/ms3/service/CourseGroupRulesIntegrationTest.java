package tn.university.ms3.service;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.university.ms3.client.Ms2HelloClient;
import tn.university.ms3.client.Ms4ClusteringClient;
import tn.university.ms3.entity.OutboxEvent;
import tn.university.ms3.repository.CourseRepository;
import tn.university.ms3.repository.EnrollmentRepository;
import tn.university.ms3.repository.GroupGenerationRequestRepository;
import tn.university.ms3.repository.GroupMemberRepository;
import tn.university.ms3.repository.OutboxEventRepository;
import tn.university.ms3.repository.StudyGroupRepository;

/** Who may do what, and from a generation to the published groups. MS2, MS4 and RabbitMQ are simulated. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ms3-rules;DB_CLOSE_DELAY=-1",
        "eureka.client.enabled=false",
        "springdoc.api-docs.enabled=false",
        "ms3.outbox.poll-interval=3600000"
})
@AutoConfigureMockMvc
class CourseGroupRulesIntegrationTest {

    private static final RequestPostProcessor TUTOR = user("tutor-1", "TUTOR");
    private static final RequestPostProcessor OTHER_TUTOR = user("tutor-2", "TUTOR");
    private static final RequestPostProcessor ADMIN = user("admin-1", "ADMIN");
    private static final RequestPostProcessor STUDENT = user("student-1", "STUDENT");

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private CourseRepository courseRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private StudyGroupRepository studyGroupRepository;
    @Autowired private GroupMemberRepository groupMemberRepository;
    @Autowired private GroupGenerationRequestRepository requestRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;
    @MockitoBean private Ms2HelloClient ms2Client;
    @MockitoBean private Ms4ClusteringClient ms4Client;

    @AfterEach
    void cleanDatabase() {
        outboxEventRepository.deleteAll();
        groupMemberRepository.deleteAll();
        studyGroupRepository.deleteAll();
        requestRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
    }

    @Test
    void aStudentEnrollsOnlyThemselves() throws Exception {
        long course = createCourse();
        when(ms2Client.getMyProfile()).thenReturn(new Ms2HelloClient.ProfileDto(11L, "student-1"));

        enroll(course, 12L, STUDENT).andExpect(status().isForbidden());
        enroll(course, 11L, STUDENT).andExpect(status().isCreated());
        enroll(course, 12L, TUTOR).andExpect(status().isCreated());
    }

    @Test
    void aStudentWithoutProfileGets404() throws Exception {
        long course = createCourse();
        FeignException notFound = org.mockito.Mockito.mock(FeignException.class);
        when(notFound.status()).thenReturn(404);
        when(ms2Client.getMyProfile()).thenThrow(notFound);

        enroll(course, 11L, STUDENT).andExpect(status().isNotFound());
        assertEquals(0, enrollmentRepository.count());
    }

    @Test
    void theTutorSeesEveryEnrollmentAndAStudentOnlyTheirs() throws Exception {
        long course = createCourse();
        when(ms2Client.getMyProfile()).thenReturn(new Ms2HelloClient.ProfileDto(11L, "student-1"));
        enroll(course, 11L, TUTOR).andExpect(status().isCreated());
        enroll(course, 12L, TUTOR).andExpect(status().isCreated());
        String url = "/api/courses/" + course + "/enrollments";

        for (RequestPostProcessor manager : List.of(TUTOR, ADMIN)) {
            mockMvc.perform(get(url).with(manager)).andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].studentId", containsInAnyOrder(11, 12)));
        }
        mockMvc.perform(get(url).with(STUDENT)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentId").value(11))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
        mockMvc.perform(get(url).with(OTHER_TUTOR)).andExpect(status().isForbidden());
        mockMvc.perform(get(url)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/courses/999999/enrollments").with(TUTOR)).andExpect(status().isNotFound());
    }

    @Test
    void aStudentWithoutProfileSeesNoEnrollment() throws Exception {
        long course = createCourse();
        enroll(course, 12L, TUTOR).andExpect(status().isCreated());
        FeignException answer = org.mockito.Mockito.mock(FeignException.class);
        when(ms2Client.getMyProfile()).thenThrow(answer);
        String url = "/api/courses/" + course + "/enrollments";

        when(answer.status()).thenReturn(404);
        mockMvc.perform(get(url).with(STUDENT)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        when(answer.status()).thenReturn(503);
        mockMvc.perform(get(url).with(STUDENT)).andExpect(status().isServiceUnavailable());
    }

    @Test
    void onlyTheTutorOfTheCourseOrAnAdminManagesIt() throws Exception {
        long course = createCourse();
        String url = "/api/courses/" + course;

        send(put(url), "{\"title\":\"Stolen\"}", OTHER_TUTOR).andExpect(status().isForbidden());
        mockMvc.perform(delete(url).with(OTHER_TUTOR)).andExpect(status().isForbidden());
        send(post(url + "/group-generation-requests"), "{\"groupCount\":1,\"criteria\":{\"skills\":1.0}}", OTHER_TUTOR)
                .andExpect(status().isForbidden());
        verify(ms4Client, never()).createRun(any());

        send(put(url), "{\"title\":\"Mine\"}", TUTOR).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Mine"))
                .andExpect(jsonPath("$.ownerAccountId").doesNotExist());
        send(put(url), "{\"title\":\"Admin\"}", ADMIN).andExpect(status().isOk());
        mockMvc.perform(delete(url).with(TUTOR)).andExpect(status().isNoContent());
    }

    @Test
    void theOwnerCannotBeChosenInTheRequest() throws Exception {
        long course = idOf(send(post("/api/courses"),
                "{\"title\":\"Spring\",\"ownerAccountId\":\"tutor-2\"}", TUTOR).andExpect(status().isCreated()));

        assertEquals("tutor-1", courseRepository.findById(course).orElseThrow().getOwnerAccountId());
    }

    @Test
    void aCourseWithoutTitleReturns400() throws Exception {
        send(post("/api/courses"), "{\"description\":\"x\"}", TUTOR).andExpect(status().isBadRequest());
        send(put("/api/courses/" + createCourse()), "{\"title\":\" \"}", TUTOR).andExpect(status().isBadRequest());
    }

    @Test
    void aCourseWithStudentsIsNotDeleted() throws Exception {
        long course = createCourse();
        enroll(course, 11L, TUTOR).andExpect(status().isCreated());

        mockMvc.perform(delete("/api/courses/" + course).with(TUTOR)).andExpect(status().isConflict());
        assertEquals(1, courseRepository.count());
    }

    @Test
    void aGenerationBecomesGroupsThatCanBePublished() throws Exception {
        long course = createCourse();
        for (long student = 11; student <= 14; student++) {
            enroll(course, student, TUTOR).andExpect(status().isCreated());
        }
        when(ms4Client.createRun(any())).thenReturn(new Ms4ClusteringClient.RunCreatedResponse("run-1", "PENDING"));
        when(ms4Client.getAssignments("run-1")).thenReturn(new Ms4ClusteringClient.AssignmentsResponse("run-1", "DONE",
                List.of(assignment(11, 1), assignment(12, 2), assignment(13, 1), assignment(14, 2))));
        String body = send(post("/api/courses/" + course + "/group-generation-requests"),
                "{\"groupCount\":2,\"criteria\":{\"skills\":1.0}}", TUTOR)
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String groups = "/api/group-generation-requests/" + objectMapper.readTree(body).get("requestId") + "/groups";

        mockMvc.perform(post(groups).with(STUDENT)).andExpect(status().isForbidden());
        mockMvc.perform(post(groups).with(OTHER_TUTOR)).andExpect(status().isNotFound());
        JsonNode created = objectMapper.readTree(mockMvc.perform(post(groups).with(TUTOR))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        mockMvc.perform(post(groups).with(TUTOR)).andExpect(status().isConflict());
        mockMvc.perform(get("/api/courses/" + course + "/groups").with(STUDENT)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Groupe 1", "Groupe 2")));

        String publish = "/api/groups/" + created.get(0).get("id") + "/publish";
        mockMvc.perform(post(publish).with(STUDENT)).andExpect(status().isForbidden());
        mockMvc.perform(post(publish).with(OTHER_TUTOR)).andExpect(status().isForbidden());
        mockMvc.perform(post(publish).with(TUTOR)).andExpect(status().isAccepted());

        assertEquals(1, outboxEventRepository.count());
        OutboxEvent event = outboxEventRepository.findAll().get(0);
        JsonNode payload = objectMapper.readTree(event.getPayload());
        assertEquals("GroupPublished", event.getEventType());
        assertEquals(created.get(0).get("id").asLong(), payload.get("groupId").asLong());
        assertEquals(course, payload.get("courseId").asLong());
        assertEquals("Groupe 1", payload.get("name").asText());
        assertEquals(4, payload.get("tutorId").asLong());
        assertEquals("[11,13]", payload.get("studentIds").toString());
    }

    @Test
    void groupsAreNotCreatedBeforeTheEndOfTheRun() throws Exception {
        long course = createCourse();
        for (long student = 11; student <= 13; student++) {
            enroll(course, student, TUTOR);
        }
        when(ms4Client.createRun(any())).thenReturn(new Ms4ClusteringClient.RunCreatedResponse("run-2", "PENDING"));
        FeignException conflict = org.mockito.Mockito.mock(FeignException.class);
        when(conflict.status()).thenReturn(409);
        when(ms4Client.getAssignments("run-2")).thenThrow(conflict);
        send(post("/api/courses/" + course + "/group-generation-requests"),
                "{\"groupCount\":1,\"criteria\":{\"skills\":1.0}}", TUTOR).andExpect(status().isAccepted());

        mockMvc.perform(post("/api/group-generation-requests/" + requestRepository.findAll().get(0).getId() + "/groups")
                .with(TUTOR)).andExpect(status().isConflict());
        assertEquals(0, studyGroupRepository.count());
    }

    @Test
    void aGroupRespectsItsCapacityAndNeedsStudentsToBePublished() throws Exception {
        var group = new tn.university.ms3.entity.StudyGroup();
        group.setName("Team A");
        group.setCapacity(2);
        group.setCourse(courseRepository.findById(createCourse()).orElseThrow());
        String url = "/api/groups/" + studyGroupRepository.save(group).getId();

        mockMvc.perform(post(url + "/publish").with(TUTOR)).andExpect(status().isConflict());
        members(url, "{\"add\":[%s,%s,%s]}", 11, 12, 13).andExpect(status().isConflict());
        assertEquals(0, groupMemberRepository.count());
        members(url, "{\"add\":[%s,%s]}", 11, 12).andExpect(status().isOk());
        members(url, "{\"add\":[%s]}", 13).andExpect(status().isConflict());
        members(url, "{\"add\":[%s],\"remove\":[11]}", 13).andExpect(status().isOk());
        send(put(url + "/members"), "{\"remove\":[12]}", OTHER_TUTOR).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/groups/999999/publish").with(TUTOR)).andExpect(status().isNotFound());
    }

    private ResultActions members(String url, String body, Object... students) throws Exception {
        Object[] json = java.util.Arrays.stream(students)
                .map(id -> "{\"userId\":" + id + ",\"role\":\"MEMBER\"}").toArray();
        return send(put(url + "/members"), body.formatted(json), TUTOR);
    }

    private long createCourse() throws Exception {
        return idOf(send(post("/api/courses"), "{\"title\":\"Spring\",\"tutorId\":4}", TUTOR)
                .andExpect(status().isCreated()));
    }

    private long idOf(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    private ResultActions enroll(long course, long student, RequestPostProcessor user) throws Exception {
        return send(post("/api/courses/" + course + "/enrollments"), "{\"studentId\":" + student + "}", user);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body, RequestPostProcessor user)
            throws Exception {
        return mockMvc.perform(request.with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static Ms4ClusteringClient.Assignment assignment(long student, int group) {
        return new Ms4ClusteringClient.Assignment(student, 0, group, 0.1);
    }

    private static RequestPostProcessor user(String account, String role) {
        return jwt().jwt(token -> token.subject(account)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
