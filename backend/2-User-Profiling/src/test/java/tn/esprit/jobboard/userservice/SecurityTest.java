package tn.esprit.jobboard.userservice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Who can do what: 401 without a token, 403 with the wrong role or on the profile of somebody else. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestTokens.class)
class SecurityTest {

    private static final String PROFILE = """
            {"firstName":"Lina","lastName":"Trabelsi","email":"lina@example.com"}""";

    @Autowired
    private MockMvc mvc;

    private final UUID student = UUID.randomUUID();

    private void check(int expected, MockHttpServletRequestBuilder request, UUID account, String role) throws Exception {
        mvc.perform(request.header("Authorization", TestTokens.bearer(account, role))).andExpect(status().is(expected));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private String createProfile() throws Exception {
        String body = mvc.perform(json(post("/api/profiles"), PROFILE)
                        .header("Authorization", TestTokens.bearer(student, "STUDENT")))
                .andExpect(status().isCreated())
                // The account comes from the token
                .andExpect(jsonPath("$.accountId").value(student.toString()))
                .andReturn().getResponse().getContentAsString();
        return "/api/profiles/" + JsonPath.read(body, "$.id");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/profiles", "/api/profiles/me", "/api/profiles/1", "/api/profiles/1/progress", "/api/skills", "/api/interests", "/api/users/cards/hello"})
    void noTokenReturns401(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/users/hello", "/v3/api-docs", "/swagger-ui/index.html", "/actuator/health", "/actuator/prometheus"})
    void publicPagesNeedNoToken(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk());
    }

    @Test
    void theCatalogueIsChangedByTutorsAndAdminsOnly() throws Exception {
        check(200, get("/api/skills"), student, "STUDENT");
        check(403, json(post("/api/skills"), "{\"name\":\"Rust\"}"), student, "STUDENT");
        check(403, delete("/api/skills/1"), student, "STUDENT");
        check(201, json(post("/api/skills"), "{\"name\":\"Rust\"}"), UUID.randomUUID(), "TUTOR");
    }

    @Test
    void onlyStudentsCreateAProfileAndOnlyStaffListsThem() throws Exception {
        check(403, json(post("/api/profiles"), PROFILE), UUID.randomUUID(), "TUTOR");
        check(403, get("/api/profiles"), student, "STUDENT");
        check(200, get("/api/profiles"), UUID.randomUUID(), "TUTOR");
    }

    @Test
    void aProfileIsChangedByItsOwnerOnly() throws Exception {
        String url = createProfile();
        UUID other = UUID.randomUUID();

        check(200, get(url), other, "STUDENT");
        check(403, json(put(url), PROFILE), other, "STUDENT");
        check(403, json(put(url + "/skills"), "{\"skills\":[]}"), other, "STUDENT");
        check(403, json(put(url + "/interests"), "{\"interestIds\":[]}"), other, "STUDENT");
        check(403, delete(url), other, "STUDENT");

        check(200, json(put(url), PROFILE), student, "STUDENT");
        check(200, json(put(url + "/skills"), "{\"skills\":[]}"), student, "STUDENT");
        check(200, json(put(url + "/interests"), "{\"interestIds\":[]}"), student, "STUDENT");
    }

    @Test
    void myProfileIsTheOneOfMyAccount() throws Exception {
        check(404, get("/api/profiles/me"), student, "STUDENT");
        String url = createProfile();
        mvc.perform(get("/api/profiles/me").header("Authorization", TestTokens.bearer(student, "STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(Integer.valueOf(url.substring(url.lastIndexOf('/') + 1))))
                .andExpect(jsonPath("$.accountId").value(student.toString()));
        // Another account never receives this profile
        check(404, get("/api/profiles/me"), UUID.randomUUID(), "STUDENT");
    }

    @Test
    void anAdminCanUpdateAndDeleteAnyProfile() throws Exception {
        String url = createProfile();
        check(200, json(put(url), PROFILE), UUID.randomUUID(), "ADMIN");
        check(204, delete(url), UUID.randomUUID(), "ADMIN");
    }
}
