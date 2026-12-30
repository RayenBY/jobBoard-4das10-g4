package tn.esprit.jobboard.userservice;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Replaces Keycloak in the tests. The token is only "account.ROLE.ROLE":
 * it is decoded into the same fields as a real Keycloak token, so SecurityConfig is really tested.
 */
@TestConfiguration
class TestTokens {

    static String bearer(UUID account, String... roles) {
        return "Bearer " + account + "." + String.join(".", roles);
    }

    @Bean
    JwtDecoder jwtDecoder() {
        return token -> {
            List<String> parts = List.of(token.split("\\."));
            return Jwt.withTokenValue(token).header("alg", "none")
                    .subject(parts.get(0))
                    .claim("realm_access", Map.of("roles", parts.subList(1, parts.size())))
                    .build();
        };
    }
}
