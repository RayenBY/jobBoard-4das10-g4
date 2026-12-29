package tn.esprit.mlclustering;

import com.jayway.jsonpath.JsonPath;
import feign.FeignException;
import feign.Request;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.esprit.mlclustering.client.EngineClient;
import tn.esprit.mlclustering.client.ProfileDTO;
import tn.esprit.mlclustering.client.UserClient;
import tn.esprit.mlclustering.entity.AlgorithmType;
import tn.esprit.mlclustering.entity.Cluster;
import tn.esprit.mlclustering.entity.ClusterAssignment;
import tn.esprit.mlclustering.entity.ClusteringRun;
import tn.esprit.mlclustering.entity.QualityReport;
import tn.esprit.mlclustering.repository.ClusterAssignmentRepository;
import tn.esprit.mlclustering.repository.ClusteringRunRepository;
import tn.esprit.mlclustering.service.RunExecutor;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The whole service without Keycloak, MS2, the Python engine and MongoDB: they are replaced by fakes. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "resilience4j.retry.instances.user-service.wait-duration=10ms"})
@AutoConfigureMockMvc
class RunApiTest {

    private static final String URL = "/api/ml-clustering/runs";
    private static final String REQUEST = """
            {"courseId":12,"studentIds":[4,7,9],"groupCount":2,"criteria":{"academicLevel":0.4,"skills":0.6}}""";

    /** The token is only the role: "TUTOR". */
    @TestConfiguration
    static class FakeKeycloak {
        @Bean
        JwtDecoder jwtDecoder() {
            return role -> Jwt.withTokenValue(role).header("alg", "none").subject("someone")
                    .claim("realm_access", Map.of("roles", List.of(role))).build();
        }
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private RunExecutor executor;
    @Autowired
    private ThreadPoolTaskExecutor background;
    @MockBean
    private ClusteringRunRepository runs;
    @MockBean
    private ClusterAssignmentRepository assignments;
    @MockBean
    private UserClient users;
    @MockBean
    private EngineClient engine;

    private final Map<String, ClusteringRun> savedRuns = new ConcurrentHashMap<>();
    private final List<ClusterAssignment> savedAssignments = Collections.synchronizedList(new ArrayList<>());

    @BeforeEach
    void fakes() {
        when(runs.save(any())).thenAnswer(call -> {
            ClusteringRun run = call.getArgument(0);
            if (run.getId() == null) {
                ReflectionTestUtils.setField(run, "id", new ObjectId().toHexString());
            }
            savedRuns.put(run.getId(), run);
            return run;
        });
        when(runs.findById(anyString())).thenAnswer(call -> Optional.ofNullable(savedRuns.get(call.<String>getArgument(0))));
        when(runs.findAllByOrderByIdDesc()).thenAnswer(call -> List.copyOf(savedRuns.values()));
        when(runs.findByStatusIn(any())).thenAnswer(call -> List.copyOf(savedRuns.values()));
        when(assignments.saveAll(any())).thenAnswer(call -> {
            call.<Iterable<ClusterAssignment>>getArgument(0).forEach(savedAssignments::add);
            return savedAssignments;
        });
        when(assignments.findByRunIdOrderByGroupIndexAscUserIdAsc(anyString())).thenAnswer(call -> List.copyOf(savedAssignments));
        when(users.findByIds(anyList(), anyString())).thenAnswer(call -> call.<List<Long>>getArgument(0).stream()
                .map(id -> new ProfileDTO(id, "4DAS", "VISUAL", 5, List.of(new ProfileDTO.Skill("Java", 3)), null)).toList());
        when(engine.cluster(any())).thenReturn(new EngineClient.Result(2, 0.5,
                List.of(new Cluster(0, "Level 4", List.of(0.1), 2), new Cluster(1, "Level 2", List.of(0.9), 1)),
                List.of(new EngineClient.Assignment(4L, 0, 1, 0.31), new EngineClient.Assignment(7L, 1, 1, 0.42),
                        new EngineClient.Assignment(9L, 0, 2, 0.27)),
                new QualityReport(0.1, 0.91)));
    }

    /** The calculation runs in the background: it must be over before the next test. */
    @AfterEach
    void waitForTheBackground() {
        await().atMost(Duration.ofSeconds(10)).until(() -> background.getActiveCount() == 0);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String role) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + role));
    }

    private ResultActions create(String body) throws Exception {
        return send(post(URL).contentType(MediaType.APPLICATION_JSON).content(body), "TUTOR");
    }

    /** Starts a run, waits for its end and returns its address. */
    private String finishedRun(String expectedStatus) throws Exception {
        String id = JsonPath.read(create(REQUEST).andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString(), "$.runId");
        await().atMost(Duration.ofSeconds(10)).until(() -> savedRuns.get(id).getStatus().isFinished());
        send(get(URL + "/" + id), "TUTOR").andExpect(status().isOk()).andExpect(jsonPath("$.status").value(expectedStatus));
        return URL + "/" + id;
    }

    private static FeignException answer(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/", Map.of(), null, null, null);
        return FeignException.errorStatus("call", feign.Response.builder().status(status).request(request).headers(Map.of()).build());
    }

    @Test
    void aRunGivesTheGroupsTheClustersAndTheQuality() throws Exception {
        String url = finishedRun("DONE");

        send(get(url), "TUTOR").andExpect(jsonPath("$.courseId").value(12)).andExpect(jsonPath("$.k").value(2))
                .andExpect(jsonPath("$.algorithm").value("KMEANS")).andExpect(jsonPath("$.features[0]").value("academicLevel"));
        send(get(url + "/clusters"), "TUTOR").andExpect(jsonPath("$[0].size").value(2));
        send(get(url + "/quality"), "TUTOR").andExpect(jsonPath("$.gpaStdDev").value(0.1)).andExpect(jsonPath("$.skillCoverage").value(0.91));
        send(get(url + "/assignments"), "TUTOR").andExpect(jsonPath("$.assignments.length()").value(3))
                .andExpect(jsonPath("$.assignments[2].userId").value(9)).andExpect(jsonPath("$.assignments[2].groupIndex").value(2));
        send(get(URL), "ADMIN").andExpect(status().isOk());
        // The token of the teacher is sent to MS2
        verify(users).findByIds(List.of(4L, 7L, 9L), "Bearer TUTOR");
    }

    @Test
    void theAnswerIsImmediateWithTheAddressOfTheRun() throws Exception {
        create(REQUEST).andExpect(status().isAccepted()).andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith(URL + "/")));
    }

    @Test
    void ms2IsCalled3TimesThenTheRunFails() throws Exception {
        when(users.findByIds(anyList(), anyString())).thenThrow(answer(503));
        String url = finishedRun("FAILED");
        verify(users, times(3)).findByIds(anyList(), anyString());
        send(get(url), "TUTOR").andExpect(jsonPath("$.errorMessage").value("User / Profiling (MS2) is unavailable"));
        send(get(url + "/assignments"), "TUTOR").andExpect(status().isConflict());
        verify(engine, never()).cluster(any());
    }

    @Test
    void aRefusedTokenIsNotTriedAgain() throws Exception {
        when(users.findByIds(anyList(), anyString())).thenThrow(answer(401));
        finishedRun("FAILED");
        verify(users, times(1)).findByIds(anyList(), anyString());
    }

    @Test
    void aStudentWithoutProfileFailsTheRun() throws Exception {
        when(users.findByIds(anyList(), anyString())).thenReturn(List.of(new ProfileDTO(4L, null, null, null, null, null)));
        send(get(finishedRun("FAILED")), "TUTOR").andExpect(jsonPath("$.errorMessage").value("No profile in MS2 for the students [7, 9]"));
    }

    @Test
    void theEngineIsDown() throws Exception {
        when(engine.cluster(any())).thenThrow(answer(500));
        finishedRun("FAILED");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "not json",
            "{\"courseId\":12,\"studentIds\":[4,7,9],\"groupCount\":4,\"criteria\":{\"skills\":1}}",
            "{\"courseId\":12,\"studentIds\":[4,7,9],\"groupCount\":0,\"criteria\":{\"skills\":1}}",
            "{\"courseId\":12,\"studentIds\":[4,7],\"groupCount\":2,\"criteria\":{\"skills\":1}}",
            "{\"courseId\":12,\"studentIds\":[4,4,9],\"groupCount\":2,\"criteria\":{\"skills\":1}}",
            "{\"courseId\":12,\"studentIds\":[4,7,9],\"groupCount\":2,\"k\":3,\"criteria\":{\"skills\":1}}",
            "{\"courseId\":12,\"studentIds\":[4,7,9],\"groupCount\":2,\"k\":1,\"criteria\":{\"skills\":1}}",
            "{\"courseId\":12,\"studentIds\":[4,7,9],\"groupCount\":2,\"criteria\":{\"skills\":0.5}}",
            "{\"courseId\":12,\"studentIds\":[4,7,9],\"groupCount\":2,\"criteria\":{\"skills\":2,\"interests\":-1}}",
            "{\"courseId\":12,\"studentIds\":[4,7,9],\"groupCount\":2,\"criteria\":{\"height\":1}}"})
    void anImpossibleRequestCreatesNoRun(String body) throws Exception {
        create(body).andExpect(status().isBadRequest());
        verify(runs, never()).save(any());
    }

    @Test
    void rolesAreChecked() throws Exception {
        String url = finishedRun("DONE");
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        for (String path : List.of(URL, url, url + "/clusters", url + "/assignments", url + "/quality")) {
            send(get(path), "STUDENT").andExpect(status().isForbidden());
        }
        send(post(URL).contentType(MediaType.APPLICATION_JSON).content(REQUEST), "STUDENT").andExpect(status().isForbidden());
        send(delete(url), "TUTOR").andExpect(status().isForbidden());
        send(delete(url), "ADMIN").andExpect(status().isNoContent());
        verify(assignments).deleteByRunId(any());
    }

    @Test
    void unknownRunReturns404() throws Exception {
        send(get(URL + "/abc"), "TUTOR").andExpect(status().isNotFound());
        send(delete(URL + "/abc"), "ADMIN").andExpect(status().isNotFound());
    }

    @Test
    void aRunThatIsNotFinishedCannotBeReadNorDeleted() throws Exception {
        String url = URL + "/" + runs.save(new ClusteringRun(12L, AlgorithmType.KMEANS, null, 2, Map.of("skills", 1.0))).getId();
        send(get(url + "/assignments"), "TUTOR").andExpect(status().isConflict());
        send(delete(url), "ADMIN").andExpect(status().isConflict());
    }

    @Test
    void aForgottenRunFails() {
        ClusteringRun old = new ClusteringRun(12L, AlgorithmType.KMEANS, null, 2, Map.of("skills", 1.0));
        ReflectionTestUtils.setField(old, "id", new ObjectId(new Date(System.currentTimeMillis() - 600_000)).toHexString());
        ClusteringRun recent = runs.save(new ClusteringRun(12L, AlgorithmType.KMEANS, null, 2, Map.of("skills", 1.0)));
        runs.save(old);
        executor.failForgottenRuns();
        assertThat(old.getErrorMessage()).isEqualTo("The calculation was interrupted");
        assertThat(recent.getErrorMessage()).isNull();
    }

    @Test
    void mongoDownReturns503() throws Exception {
        when(runs.findAllByOrderByIdDesc()).thenThrow(new DataAccessResourceFailureException("down"));
        send(get(URL), "TUTOR").andExpect(status().isServiceUnavailable());
    }

    @Test
    void theDocumentationIsPublicAndAsksForAToken() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearer.scheme").value("bearer"));
    }
}
