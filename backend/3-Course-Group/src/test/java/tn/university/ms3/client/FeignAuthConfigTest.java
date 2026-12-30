package tn.university.ms3.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import feign.RequestTemplate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tn.university.ms3.config.FeignAuthConfig;

class FeignAuthConfigTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void forwardsCurrentJwtAsBearerAuthorizationHeader() {
        Jwt jwt = Jwt.withTokenValue("synthetic-test-token")
                .header("alg", "none")
                .claim("sub", "synthetic-test-user")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        RequestTemplate request = new RequestTemplate();

        new FeignAuthConfig().forwardToken().apply(request);

        assertEquals(List.of("Bearer synthetic-test-token"),
                request.headers().get(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void doesNotAddAuthorizationHeaderWhenNoJwtIsAuthenticated() {
        SecurityContextHolder.clearContext();
        RequestTemplate request = new RequestTemplate();

        new FeignAuthConfig().forwardToken().apply(request);

        assertNull(request.headers().get(HttpHeaders.AUTHORIZATION));
    }
}
