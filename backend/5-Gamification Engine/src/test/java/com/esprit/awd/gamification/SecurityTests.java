package com.esprit.awd.gamification;

import com.esprit.awd.gamification.config.FeignAuthInterceptor;
import com.esprit.awd.gamification.config.SecurityConfig;
import com.esprit.awd.gamification.repository.BadgeRepository;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lot 8 : securite Keycloak. Les jetons sont simules (jwt()) : aucun Keycloak necessaire pour ces tests. */
@SpringBootTest
@ActiveProfiles("h2")
class SecurityTests {

    private static final String API = "/api/gamification";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private BadgeRepository badgeRepository;
    @Autowired
    private StudentBadgeRepository studentBadgeRepository;
    @Autowired
    private PointTransactionRepository transactionRepository;
    @Autowired
    private StudentGamificationRepository studentRepository;
    @Autowired
    private TeamRepository teamRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void clean() {
        RequestContextHolder.resetRequestAttributes();
        studentBadgeRepository.deleteAll();
        transactionRepository.deleteAll();
        studentRepository.deleteAll();
        teamRepository.deleteAll();
        badgeRepository.findAll().stream()
                .filter(b -> b.getName().startsWith("T8"))
                .forEach(badgeRepository::delete);
    }

    private static RequestPostProcessor as(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static final String POINTS_BODY = "{\"studentId\":9001,\"points\":5,\"reason\":\"T8\"}";
    private static final String BADGE_BODY = "{\"name\":\"T8 badge\",\"description\":\"d\",\"condition\":\"POINTS>=99999\"}";

    // ------------------------------------------------------------ sans jeton : 401 (ou public)

    @Test
    void publicEndpointsNeedNoToken() throws Exception {
        mvc.perform(get(API + "/hello")).andExpect(status().isOk());
        int docs = mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getStatus();
        assertNotEquals(401, docs);
        assertNotEquals(403, docs);
    }

    @Test
    void readingWithoutTokenIsUnauthorized() throws Exception {
        for (String url : List.of("/levels", "/badges", "/avatars", "/leaderboard", "/students/1", "/teams")) {
            mvc.perform(get(API + url)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void writingWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(post(API + "/points").contentType(MediaType.APPLICATION_JSON).content(POINTS_BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(API + "/badges").contentType(MediaType.APPLICATION_JSON).content(BADGE_BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete(API + "/teams/1")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------ lecture : tout utilisateur connecte

    @Test
    void anyLoggedUserCanRead() throws Exception {
        for (String role : List.of("STUDENT", "TUTOR", "ADMIN")) {
            mvc.perform(get(API + "/levels").with(as(role))).andExpect(status().isOk());
            mvc.perform(get(API + "/leaderboard").with(as(role))).andExpect(status().isOk());
        }
    }

    // ------------------------------------------------------------ points et actions : TUTOR, ADMIN

    @Test
    void onlyTutorAndAdminCanAddPoints() throws Exception {
        mvc.perform(post(API + "/points").with(as("STUDENT")).contentType(MediaType.APPLICATION_JSON).content(POINTS_BODY))
                .andExpect(status().isForbidden());
        mvc.perform(post(API + "/points").with(as("TUTOR")).contentType(MediaType.APPLICATION_JSON).content(POINTS_BODY))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(post(API + "/points").with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":9002,\"points\":5,\"reason\":\"T8\"}"))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void studentCannotRecordActions() throws Exception {
        mvc.perform(post(API + "/actions").with(as("STUDENT")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":9001,\"actionType\":\"PEER_HELP\"}"))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ catalogue : ADMIN

    @Test
    void catalogueWritesAreReservedToAdmin() throws Exception {
        for (String role : List.of("STUDENT", "TUTOR")) {
            mvc.perform(post(API + "/badges").with(as(role)).contentType(MediaType.APPLICATION_JSON).content(BADGE_BODY))
                    .andExpect(status().isForbidden());
            mvc.perform(put(API + "/badges/1").with(as(role)).contentType(MediaType.APPLICATION_JSON).content(BADGE_BODY))
                    .andExpect(status().isForbidden());
            mvc.perform(delete(API + "/levels/1").with(as(role))).andExpect(status().isForbidden());
            mvc.perform(post(API + "/levels").with(as(role)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"T8 level\",\"requiredPoints\":99999}"))
                    .andExpect(status().isForbidden());
            mvc.perform(post(API + "/avatars").with(as(role)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"T8 avatar\",\"requiredPoints\":0}"))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(post(API + "/badges").with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(BADGE_BODY))
                .andExpect(status().isCreated());
        mvc.perform(delete(API + "/badges/999999").with(as("ADMIN"))).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------ avatar : STUDENT, ADMIN

    @Test
    void studentCanChooseAnAvatarButTutorCannot() throws Exception {
        String body = "{\"avatarId\":1}";
        mvc.perform(put(API + "/students/9999/avatar").with(as("TUTOR")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        // autorise : l'etudiant 9999 n'a pas de profil, donc 404 (et non 403)
        mvc.perform(put(API + "/students/9999/avatar").with(as("STUDENT")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mvc.perform(put(API + "/students/9999/avatar").with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------ equipes

    @Test
    void teamsRulesFollowTheRoles() throws Exception {
        String team = "{\"groupId\":9100,\"name\":\"T8 equipe\"}";
        mvc.perform(post(API + "/teams").with(as("STUDENT")).contentType(MediaType.APPLICATION_JSON).content(team))
                .andExpect(status().isForbidden());
        mvc.perform(post(API + "/teams").with(as("TUTOR")).contentType(MediaType.APPLICATION_JSON).content(team))
                .andExpect(status().isCreated());
        mvc.perform(delete(API + "/teams/9100").with(as("TUTOR"))).andExpect(status().isForbidden());
        mvc.perform(delete(API + "/teams/9100").with(as("ADMIN"))).andExpect(status().isNoContent());
    }

    // ------------------------------------------------------------ roles Keycloak -> autorites Spring

    @Test
    void keycloakRealmRolesBecomeRoleAuthorities() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("ADMIN", "STUDENT"))).build();
        Collection<GrantedAuthority> authorities = SecurityConfig.realmRoles(jwt);
        assertEquals(List.of("ROLE_ADMIN", "ROLE_STUDENT"),
                authorities.stream().map(GrantedAuthority::getAuthority).toList());
    }

    @Test
    void tokenWithoutRolesGivesNoAuthority() {
        Jwt noClaim = Jwt.withTokenValue("t").header("alg", "none").claim("sub", "x").build();
        assertTrue(SecurityConfig.realmRoles(noClaim).isEmpty());
        Jwt noRoles = Jwt.withTokenValue("t").header("alg", "none").claim("realm_access", Map.of()).build();
        assertTrue(SecurityConfig.realmRoles(noRoles).isEmpty());
    }

    // ------------------------------------------------------------ transmission du jeton (OpenFeign)

    @Test
    void feignForwardsTheIncomingToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer abc.def.ghi");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        RequestTemplate template = new RequestTemplate();
        new FeignAuthInterceptor().apply(template);

        assertEquals(List.of("Bearer abc.def.ghi"), List.copyOf(template.headers().get("Authorization")));
    }

    @Test
    void feignAddsNothingWithoutIncomingRequestOrToken() {
        RequestTemplate noRequest = new RequestTemplate();
        new FeignAuthInterceptor().apply(noRequest);
        assertFalse(noRequest.headers().containsKey("Authorization"));

        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
        RequestTemplate noToken = new RequestTemplate();
        new FeignAuthInterceptor().apply(noToken);
        assertFalse(noToken.headers().containsKey("Authorization"));
    }
}
