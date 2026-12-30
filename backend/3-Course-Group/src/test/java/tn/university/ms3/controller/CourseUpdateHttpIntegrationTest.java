package tn.university.ms3.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tn.university.ms3.entity.Course;
import tn.university.ms3.repository.CourseRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:course-put-http;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false",
        "springdoc.api-docs.path=/contract-docs",
        "springdoc.swagger-ui.enabled=false",
        "ms3.outbox.poll-interval=3600000"
})
class CourseUpdateHttpIntegrationTest {

    private static final String TOKEN = "course-put-http-test-token";
    private static final String REQUEST_JSON = """
            {
              "title": "Cours de test modifié",
              "description": "Description mise à jour",
              "subject": "Informatique",
              "level": "Intermédiaire"
            }
            """;

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private Course course;

    @BeforeEach
    void setUp() {
        courseRepository.deleteAll();
        course = new Course();
        course.setTitle("Cours de test initial");
        course = courseRepository.saveAndFlush(course);

        Jwt adminJwt = Jwt.withTokenValue(TOKEN)
                .header("alg", "none")
                .subject("course-put-http-admin")
                .claim("realm_access", Map.of("roles", List.of("ADMIN")))
                .build();
        when(jwtDecoder.decode(TOKEN)).thenReturn(adminJwt);
    }

    @Test
    void putCourseAcceptsTheReportedJsonOverRealHttp() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(TOKEN);

        ResponseEntity<String> response = restTemplate.exchange(
                "http://localhost:" + port + "/api/courses/" + course.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(REQUEST_JSON, headers),
                String.class);

        assertEquals(200, response.getStatusCode().value(), response.getBody());
        assertTrue(response.getBody().contains("Cours de test modifié"), response.getBody());
        assertTrue(response.getBody().contains("Intermédiaire"), response.getBody());
    }

    @Test
    void putCourseReturnsBadRequestForTheReportedJsonEncodedAsLatin1() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(TOKEN);
        byte[] body = REQUEST_JSON.getBytes(StandardCharsets.ISO_8859_1);

        ResponseEntity<String> response = restTemplate.exchange(
                "http://localhost:" + port + "/api/courses/" + course.getId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                String.class);

        assertEquals(400, response.getStatusCode().value(), response.getBody());
    }

    @Test
    void generatedOpenApiDocumentsCourseGroupEnrollmentAndBearerContracts() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(TOKEN);
        ResponseEntity<String> response = restTemplate.exchange(
                "http://localhost:" + port + "/contract-docs",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class);

        assertEquals(200, response.getStatusCode().value(), response.getBody());
        JsonNode document = objectMapper.readTree(response.getBody());
        assertEquals("http", document.at("/components/securitySchemes/bearerAuth/type").asText());
        assertEquals("bearer", document.at("/components/securitySchemes/bearerAuth/scheme").asText());
        assertEquals("JWT", document.at("/components/securitySchemes/bearerAuth/bearerFormat").asText());

        JsonNode paths = document.path("paths");
        assertTrue(paths.has("/api/courses"));
        assertTrue(paths.has("/api/courses/{id}"));
        assertTrue(paths.has("/api/courses/{id}/groups"));
        assertTrue(paths.has("/api/courses/{id}/enrollments"));
        assertTrue(paths.has("/api/groups/{id}"));
        assertTrue(paths.has("/api/groups/{id}/members"));
        assertTrue(paths.has("/api/enrollments/{id}/complete"));

        assertResponseCodes(paths.path("/api/courses").path("post"), "201", "400", "401", "403");
        assertResponseCodes(paths.path("/api/courses").path("get"), "200", "401", "403");
        assertResponseCodes(paths.path("/api/courses/{id}").path("get"), "200", "400", "401", "403", "404");
        assertResponseCodes(paths.path("/api/courses/{id}").path("put"), "200", "400", "401", "403", "404");
        assertResponseCodes(paths.path("/api/courses/{id}").path("delete"), "204", "400", "401", "403", "404");
        assertResponseCodes(paths.path("/api/courses/{id}/groups").path("get"), "200", "400", "401", "403", "404");
        assertResponseCodes(paths.path("/api/courses/{id}/enrollments").path("post"),
                "201", "400", "401", "403", "404", "409", "503");
        assertResponseCodes(paths.path("/api/groups/{id}").path("get"), "200", "400", "401", "403", "404");
        assertResponseCodes(paths.path("/api/groups/{id}/members").path("put"),
                "200", "400", "401", "403", "404", "503");
        assertResponseCodes(paths.path("/api/enrollments/{id}/complete").path("post"),
                "200", "400", "401", "403", "404", "409");

        assertRequestSchema(paths.path("/api/courses").path("post"), "Course");
        assertRequestSchema(paths.path("/api/courses/{id}").path("put"), "Course");
        assertRequestSchema(paths.path("/api/courses/{id}/enrollments").path("post"), "EnrollmentRequest");
        assertRequestSchema(paths.path("/api/groups/{id}/members").path("put"), "UpdateGroupMembersRequest");
        assertTrue(document.path("security").get(0).has("bearerAuth"));
    }

    private void assertResponseCodes(JsonNode operation, String... codes) {
        JsonNode responses = operation.path("responses");
        for (String code : codes) {
            assertTrue(responses.has(code), "Missing documented response " + code + " in " + operation);
        }
    }

    private void assertRequestSchema(JsonNode operation, String schemaName) {
        String reference = operation.at("/requestBody/content/application~1json/schema/$ref").asText();
        assertTrue(reference.endsWith("/" + schemaName), "Unexpected request schema reference: " + reference);
    }
}
