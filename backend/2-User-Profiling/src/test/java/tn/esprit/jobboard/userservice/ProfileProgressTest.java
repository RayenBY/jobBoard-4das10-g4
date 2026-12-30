package tn.esprit.jobboard.userservice;

import com.jayway.jsonpath.JsonPath;
import feign.FeignException;
import feign.Request;
import feign.codec.DecodeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tn.esprit.jobboard.userservice.client.GamificationClient;
import tn.esprit.jobboard.userservice.client.GamificationStudent;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** GET /api/profiles/{id}/progress. Gamification is simulated. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestTokens.class)
class ProfileProgressTest {

    private static final Request CALL = Request.create(Request.HttpMethod.GET, "/", Map.of(), null, null, null);

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private GamificationClient gamificationClient;

    private final String token = TestTokens.bearer(UUID.randomUUID(), "STUDENT");
    private long id;

    @BeforeEach
    void createProfile() throws Exception {
        String body = mvc.perform(post("/api/profiles").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Lina\",\"lastName\":\"Trabelsi\",\"email\":\"lina@example.com\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        id = JsonPath.<Integer>read(body, "$.id");
    }

    private ResultActions progress(long profileId) throws Exception {
        return mvc.perform(get("/api/profiles/" + profileId + "/progress").header("Authorization", token));
    }

    @Test
    void returnsTheProfileWithItsPointsLevelAndBadges() throws Exception {
        when(gamificationClient.findStudent(id)).thenReturn(new GamificationStudent(120,
                new GamificationStudent.Level("Beginner"), List.of(new GamificationStudent.Badge("First step"))));

        progress(id).andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(id))
                .andExpect(jsonPath("$.firstName").value("Lina"))
                .andExpect(jsonPath("$.totalPoints").value(120))
                .andExpect(jsonPath("$.level").value("Beginner"))
                .andExpect(jsonPath("$.badges", contains("First step")));
    }

    @Test
    void aLearnerWithoutPointsHasZero() throws Exception {
        when(gamificationClient.findStudent(id)).thenThrow(new FeignException.NotFound("unknown", CALL, null, null));

        progress(id).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPoints").value(0))
                .andExpect(jsonPath("$.level").value(nullValue()))
                .andExpect(jsonPath("$.badges", hasSize(0)));
    }

    @Test
    void unknownProfileReturns404WithoutCallingGamification() throws Exception {
        progress(999999).andExpect(status().isNotFound());
        verify(gamificationClient, never()).findStudent(anyLong());
    }

    @Test
    void gamificationStoppedReturns503AndTheProfileStillWorks() throws Exception {
        when(gamificationClient.findStudent(id)).thenThrow(new FeignException.ServiceUnavailable("down", CALL, null, null));

        progress(id).andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.title").value("Service unavailable"));
        mvc.perform(get("/api/profiles/" + id).header("Authorization", token)).andExpect(status().isOk());
    }

    @Test
    void unreadableAnswerReturns502() throws Exception {
        when(gamificationClient.findStudent(id)).thenThrow(new DecodeException(200, "not JSON", CALL));

        progress(id).andExpect(status().isBadGateway());
    }
}
