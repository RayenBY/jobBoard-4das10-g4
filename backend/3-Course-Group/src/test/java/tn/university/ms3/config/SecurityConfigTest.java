package tn.university.ms3.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.university.ms3.controller.CourseController;
import tn.university.ms3.controller.EnrollmentController;
import tn.university.ms3.controller.GroupGenerationController;
import tn.university.ms3.controller.StudyGroupController;
import tn.university.ms3.dto.EnrollmentResponse;
import tn.university.ms3.dto.GroupGenerationRequestResponse;
import tn.university.ms3.dto.GroupGenerationStatusResponse;
import tn.university.ms3.dto.GroupGenerationAssignmentsResponse;
import tn.university.ms3.entity.Course;
import tn.university.ms3.entity.EnrollmentStatus;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.service.CourseService;
import tn.university.ms3.service.EnrollmentService;
import tn.university.ms3.service.GroupGenerationService;
import tn.university.ms3.service.StudyGroupService;

@WebMvcTest(controllers = {
        SecurityProbeController.class,
        CourseController.class,
        StudyGroupController.class,
        EnrollmentController.class,
        GroupGenerationController.class
}, properties = "ms3.security.swagger-public=true")
@Import({SecurityConfig.class, SecurityConfigTest.TestJwtDecoderConfiguration.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private StudyGroupService studyGroupService;

    @MockitoBean
    private EnrollmentService enrollmentService;

    @MockitoBean
    private GroupGenerationService groupGenerationService;

    @BeforeEach
    void setUp() {
        Course course = new Course();
        course.setId(1L);
        course.setTitle("Security test course");
        when(courseService.create(any(Course.class))).thenReturn(course);
        when(courseService.findAll()).thenReturn(List.of(course));
        when(courseService.findById(1L)).thenReturn(course);
        when(courseService.update(eq(1L), any(Course.class))).thenReturn(course);
        doNothing().when(courseService).delete(1L);

        StudyGroup group = new StudyGroup();
        group.setId(1L);
        group.setName("Security test group");
        when(studyGroupService.findById(1L)).thenReturn(group);
        when(studyGroupService.findByCourseId(1L)).thenReturn(List.of(group));
        when(studyGroupService.updateMembers(eq(1L), any())).thenReturn(List.of());

        when(enrollmentService.complete(1L)).thenReturn(
                new EnrollmentResponse(1L, 1L, 11L, 0.0, EnrollmentStatus.COMPLETED, null, null));
        when(groupGenerationService.create(eq(1L), any(), any()))
                .thenReturn(new GroupGenerationRequestResponse(5L, 1L, "run-1", "PENDING"));
        when(groupGenerationService.getStatus(eq(5L), any()))
                .thenReturn(new GroupGenerationStatusResponse(
                        5L, 1L, "run-1", "PENDING", "KMEANS", 2, 2,
                        Map.of("skills", 1.0), List.of(), null, null, null, null));
        when(groupGenerationService.getAssignments(eq(5L), any()))
                .thenReturn(new GroupGenerationAssignmentsResponse(5L, 1L, "run-1", "DONE", List.of()));
    }

    @Test
    void requestWithoutJwtReturns401() throws Exception {
        mockMvc.perform(get("/api/security-test").accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void prometheusScrapeIsPublicButActuatorInfoRemainsAuthenticated() throws Exception {
        mockMvc.perform(get("/actuator/prometheus").accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isOk());
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validJwtWithoutRecognizedSkilloomRoleReturns403() throws Exception {
        perform("valid-no-role", () -> get("/api/security-test"), status().isForbidden());
    }

    @Test
    void studentCannotCreateUpdateOrDeleteCoursesManageGroupMembersOrCompleteEnrollment() throws Exception {
        assertRoleStatus("valid-student", () -> post("/api/courses")
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"test\"}"),
                status().isForbidden());
        assertRoleStatus("valid-student", () -> put("/api/courses/1")
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"test\"}"),
                status().isForbidden());
        assertRoleStatus("valid-student", () -> delete("/api/courses/1"), status().isForbidden());
        assertRoleStatus("valid-student", () -> put("/api/groups/1/members")
                .contentType(MediaType.APPLICATION_JSON).content("{\"add\":[],\"remove\":[]}"),
                status().isForbidden());
        assertRoleStatus("valid-student", () -> post("/api/enrollments/1/complete"), status().isForbidden());
    }

    @Test
    void tutorAndAdminKeepAccessToCourseGroupAndCompletionWrites() throws Exception {
        for (String roleToken : List.of("valid-tutor", "valid-admin")) {
            assertRoleStatus(roleToken, () -> post("/api/courses")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"test\"}"),
                    status().isCreated());
            assertRoleStatus(roleToken, () -> put("/api/courses/1")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"test\"}"),
                    status().isOk());
            assertRoleStatus(roleToken, () -> delete("/api/courses/1"), status().isNoContent());
            assertRoleStatus(roleToken, () -> put("/api/groups/1/members")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"add\":[],\"remove\":[]}"),
                    status().isOk());
            assertRoleStatus(roleToken, () -> post("/api/enrollments/1/complete"), status().isOk());
        }
    }

    @Test
    void onlyTutorsCanRequestOrReadGenerationRuns() throws Exception {
        String body = "{\"groupCount\":2,\"criteria\":{\"skills\":1.0}}";
        assertRoleStatus("valid-student", () -> post("/api/courses/1/group-generation-requests")
                .contentType(MediaType.APPLICATION_JSON).content(body), status().isForbidden());
        assertRoleStatus("valid-admin", () -> post("/api/courses/1/group-generation-requests")
                .contentType(MediaType.APPLICATION_JSON).content(body), status().isForbidden());
        assertRoleStatus("valid-tutor", () -> post("/api/courses/1/group-generation-requests")
                .contentType(MediaType.APPLICATION_JSON).content(body), status().isAccepted());
        assertRoleStatus("valid-student", () -> get("/api/group-generation-requests/5"), status().isForbidden());
        assertRoleStatus("valid-admin", () -> get("/api/group-generation-requests/5"), status().isForbidden());
        assertRoleStatus("valid-tutor", () -> get("/api/group-generation-requests/5"), status().isOk());
    }

    @Test
    void courseAndGroupReadsRemainAvailableToAllThreeRoles() throws Exception {
        for (String roleToken : List.of("valid-student", "valid-tutor", "valid-admin")) {
            assertRoleStatus(roleToken, () -> get("/api/courses"), status().isOk());
            assertRoleStatus(roleToken, () -> get("/api/courses/1"), status().isOk());
            assertRoleStatus(roleToken, () -> get("/api/courses/1/groups"), status().isOk());
            assertRoleStatus(roleToken, () -> get("/api/groups/1"), status().isOk());
        }
    }

    @Test
    void swaggerDocumentationCanBePublicInDevelopment() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    void convertsKeycloakRealmRolesToSpringAuthorities() {
        Jwt jwt = Jwt.withTokenValue("test")
                .header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("STUDENT", "TUTOR", "ADMIN", "UNKNOWN")))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();

        Set<String> authorities = jwtAuthenticationConverter.convert(jwt).getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .collect(Collectors.toSet());

        assertThat(authorities).containsExactlyInAnyOrder("ROLE_STUDENT", "ROLE_TUTOR", "ROLE_ADMIN");
    }

    private void assertRoleStatus(
            String token, Supplier<MockHttpServletRequestBuilder> request, ResultMatcher expectedStatus)
            throws Exception {
        perform(token, request, expectedStatus);
    }

    private void perform(
            String token, Supplier<MockHttpServletRequestBuilder> request, ResultMatcher expectedStatus)
            throws Exception {
        mockMvc.perform(request.get()
                        .header("Authorization", "Bearer " + token)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(expectedStatus);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestJwtDecoderConfiguration {

        @Bean
        JwtDecoder testJwtDecoder() {
            return token -> {
                Collection<String> roles = switch (token) {
                    case "valid-student" -> List.of("STUDENT");
                    case "valid-tutor" -> List.of("TUTOR");
                    case "valid-admin" -> List.of("ADMIN");
                    default -> List.of();
                };
                Instant now = Instant.now();
                return Jwt.withTokenValue(token)
                        .header("alg", "none")
                        .subject("test-" + token)
                        .claim("realm_access", Map.of("roles", roles))
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(300))
                        .build();
            };
        }
    }
}
