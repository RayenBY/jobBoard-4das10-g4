package tn.esprit.jobboard.userservice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.esprit.jobboard.userservice.client.StudentCardClient;

import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Integration tests: the whole service with an H2 database. Only the call to Student Cards is simulated. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private StudentCardClient studentCardClient;

    private static String profile(UUID accountId, String firstName) {
        return """
                {"accountId":"%s","firstName":"%s","lastName":"Trabelsi","email":"lina@example.com",
                 "academicLevel":"4eme annee","learningStyle":"VISUAL","weeklyHours":10}
                """.formatted(accountId, firstName);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private int createProfile() throws Exception {
        String body = send(post("/api/profiles"), profile(UUID.randomUUID(), "Lina"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private int firstId(String url, int index) throws Exception {
        return JsonPath.read(mvc.perform(get(url)).andReturn().getResponse().getContentAsString(), "$[" + index + "].id");
    }

    @Test
    void createThenReadAProfile() throws Exception {
        int id = createProfile();

        mvc.perform(get("/api/profiles/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Lina"))
                .andExpect(jsonPath("$.learningStyle").value("VISUAL"))
                .andExpect(jsonPath("$.skills", hasSize(0)))
                .andExpect(jsonPath("$.interests", hasSize(0)));
    }

    @Test
    void createReturnsTheLocationOfTheProfile() throws Exception {
        send(post("/api/profiles"), profile(UUID.randomUUID(), "Lina"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("/api/profiles/")));
    }

    @Test
    void sameAccountTwiceReturns409() throws Exception {
        UUID accountId = UUID.randomUUID();
        send(post("/api/profiles"), profile(accountId, "Lina")).andExpect(status().isCreated());
        send(post("/api/profiles"), profile(accountId, "Sami")).andExpect(status().isConflict());
    }

    @Test
    void invalidProfileReturns400() throws Exception {
        send(post("/api/profiles"), profile(UUID.randomUUID(), "")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").value("firstName is required"));
    }

    @Test
    void unknownProfileReturns404() throws Exception {
        mvc.perform(get("/api/profiles/999999")).andExpect(status().isNotFound());
        send(put("/api/profiles/999999"), profile(UUID.randomUUID(), "Lina")).andExpect(status().isNotFound());
    }

    @Test
    void idsReturnsOnlyTheRequestedProfiles() throws Exception {
        int first = createProfile();
        int second = createProfile();
        createProfile();

        mvc.perform(get("/api/profiles").param("ids", first + "," + second)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", containsInAnyOrder(first, second)));
    }

    @Test
    void skillsAreAddedChangedAndRemoved() throws Exception {
        String url = "/api/profiles/" + createProfile() + "/skills";
        int a = firstId("/api/skills", 0);
        int b = firstId("/api/skills", 1);
        int c = firstId("/api/skills", 2);

        send(put(url), """
                {"skills":[{"skillId":%d,"level":2,"yearsOfPractice":1},{"skillId":%d,"level":3}]}""".formatted(a, b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills[*].skillId", containsInAnyOrder(a, b)));

        // a: new level, b: removed, c: added
        send(put(url), """
                {"skills":[{"skillId":%d,"level":5,"yearsOfPractice":4},{"skillId":%d,"level":1}]}""".formatted(a, c))
                .andExpect(status().isOk());
        mvc.perform(get(url.replace("/skills", "")))
                .andExpect(jsonPath("$.skills[*].skillId", containsInAnyOrder(a, c)))
                .andExpect(jsonPath("$.skills[?(@.skillId==" + a + ")].level", hasItem(5)));
    }

    @Test
    void wrongSkillsAreRefused() throws Exception {
        String url = "/api/profiles/" + createProfile() + "/skills";
        int a = firstId("/api/skills", 0);

        send(put(url), """
                {"skills":[{"skillId":%d,"level":6}]}""".formatted(a)).andExpect(status().isBadRequest());
        send(put(url), """
                {"skills":[{"skillId":%d,"level":1},{"skillId":%d,"level":2}]}""".formatted(a, a))
                .andExpect(status().isBadRequest());
        send(put(url), "{}").andExpect(status().isBadRequest());
        send(put(url), """
                {"skills":[{"skillId":999999,"level":3}]}""").andExpect(status().isNotFound());
    }

    @Test
    void interestsAreReplaced() throws Exception {
        String url = "/api/profiles/" + createProfile() + "/interests";
        int a = firstId("/api/interests", 0);
        int b = firstId("/api/interests", 1);

        send(put(url), "{\"interestIds\":[" + a + "," + b + "]}").andExpect(status().isOk())
                .andExpect(jsonPath("$.interests", hasSize(2)));
        send(put(url), "{\"interestIds\":[" + b + "]}").andExpect(status().isOk());
        mvc.perform(get(url.replace("/interests", "")))
                .andExpect(jsonPath("$.interests[*].id", containsInAnyOrder(b)));
        send(put(url), "{\"interestIds\":[999999]}").andExpect(status().isNotFound());
    }

    @Test
    void addASkillToTheCatalogue() throws Exception {
        send(post("/api/skills"), "{\"name\":\"Kubernetes\",\"category\":\"DevOps\"}").andExpect(status().isCreated());
        send(post("/api/skills"), "{\"name\":\"kubernetes\"}").andExpect(status().isConflict());
        send(post("/api/skills"), "{\"name\":\"\"}").andExpect(status().isBadRequest());
        mvc.perform(get("/api/skills")).andExpect(jsonPath("$[*].name", hasItem("Kubernetes")));
    }

    @Test
    void deleteAProfileWithItsSkillsAndInterests() throws Exception {
        String url = "/api/profiles/" + createProfile();
        int skill = firstId("/api/skills", 0);
        int interest = firstId("/api/interests", 0);
        send(put(url + "/skills"), "{\"skills\":[{\"skillId\":" + skill + ",\"level\":3}]}").andExpect(status().isOk());
        send(put(url + "/interests"), "{\"interestIds\":[" + interest + "]}").andExpect(status().isOk());

        mvc.perform(delete(url)).andExpect(status().isNoContent());

        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(delete(url)).andExpect(status().isNotFound());
        // The catalogues are not changed
        mvc.perform(get("/api/skills")).andExpect(jsonPath("$[*].id", hasItem(skill)));
        mvc.perform(get("/api/interests")).andExpect(jsonPath("$[*].id", hasItem(interest)));
    }

    @Test
    void aSkillIsDeletedOnlyWhenNoProfileUsesIt() throws Exception {
        String body = send(post("/api/skills"), "{\"name\":\"Cobol\"}").andReturn().getResponse().getContentAsString();
        int skill = JsonPath.read(body, "$.id");
        String profile = "/api/profiles/" + createProfile();
        send(put(profile + "/skills"), "{\"skills\":[{\"skillId\":" + skill + ",\"level\":3}]}").andExpect(status().isOk());

        mvc.perform(delete("/api/skills/" + skill)).andExpect(status().isConflict());

        send(put(profile + "/skills"), "{\"skills\":[]}").andExpect(status().isOk());
        mvc.perform(delete("/api/skills/" + skill)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/skills/" + skill)).andExpect(status().isNotFound());
    }

    @Test
    void helloOfStudentCardsStillWorks() throws Exception {
        when(studentCardClient.hello()).thenReturn("hello from cards");
        mvc.perform(get("/api/users/cards/hello")).andExpect(status().isOk())
                .andExpect(content().string(endsWith("from cards")));
    }
}
