package tn.esprit.scheduling;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
        "eureka.client.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
@AutoConfigureMockMvc
class SchedulingServiceApplicationTests {

    private static final String ROOM = "{\"name\":\"A12\",\"capacity\":30}";

    @Autowired
    private MockMvc mvc;

    @Test
    void refusesARequestWithoutToken() throws Exception {
        mvc.perform(get("/api/scheduling/rooms")).andExpect(status().isUnauthorized());
    }

    @Test
    void refusesRoomCreationByAStudent() throws Exception {
        mvc.perform(post("/api/scheduling/rooms").contentType(MediaType.APPLICATION_JSON).content(ROOM)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void letsAnAdminCreateARoom() throws Exception {
        mvc.perform(post("/api/scheduling/rooms").contentType(MediaType.APPLICATION_JSON).content(ROOM)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isCreated());
    }
}
