package tn.esprit.scheduling.config;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        String sessions = "/api/scheduling/sessions/**";
        String deadlines = "/api/scheduling/deadlines/**";
        String rooms = "/api/scheduling/rooms/**";
        String participants = "/api/scheduling/participants/*";

        return http
                .csrf(csrf -> csrf.disable()) // stateless API: no session cookie to protect
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.frameOptions(f -> f.sameOrigin())) // H2 console
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                antMatcher("/api/scheduling/hello"), antMatcher("/actuator/health/**"),
                                antMatcher("/actuator/prometheus"), antMatcher("/v3/api-docs/**"),
                                antMatcher("/swagger-ui/**"), antMatcher("/swagger-ui.html"),
                                antMatcher("/h2-console/**"), antMatcher("/error")).permitAll()
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/scheduling/**")).authenticated()
                        .requestMatchers(antMatcher(rooms)).hasRole("ADMIN")
                        .requestMatchers(antMatcher(sessions), antMatcher(deadlines)).hasAnyRole("TUTOR", "ADMIN")
                        .requestMatchers(antMatcher(HttpMethod.DELETE, participants)).hasAnyRole("TUTOR", "ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(keycloakConverter())))
                .build();
    }

    // Keycloak puts roles in realm_access.roles; Spring expects ROLE_xxx
    private Converter<Jwt, AbstractAuthenticationToken> keycloakConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> access = jwt.getClaimAsMap("realm_access");
            if (access == null || !(access.get("roles") instanceof List<?> roles)) {
                return List.of();
            }
            return roles.stream()
                    .<org.springframework.security.core.GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                    .toList();
        });
        return converter;
    }
}
