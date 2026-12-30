package com.awd.feedback.config;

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
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        String surveys = "/api/feedback/surveys/**";
        String groups = "/api/feedback/groups/**";

        return http
                .csrf(csrf -> csrf.disable()) // API sans session : pas de cookie a proteger
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                antMatcher("/api/feedback/hello"), antMatcher("/actuator/health/**"),
                                antMatcher("/actuator/prometheus"), antMatcher("/v3/api-docs/**"),
                                antMatcher("/swagger-ui/**"), antMatcher("/swagger-ui.html"),
                                antMatcher("/error")).permitAll()
                        // Un etudiant (tout role authentifie) peut repondre anonymement a un sondage
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/feedback/surveys/*/responses")).authenticated()
                        // Lecture : tout utilisateur authentifie
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/feedback/**")).authenticated()
                        // Ecriture : reservee au tuteur et a l'admin
                        .requestMatchers(antMatcher(surveys), antMatcher(groups)).hasAnyRole("TUTOR", "ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(keycloakConverter())))
                .build();
    }

    // Keycloak met les roles dans realm_access.roles ; Spring attend ROLE_xxx
    private Converter<Jwt, AbstractAuthenticationToken> keycloakConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> access = jwt.getClaimAsMap("realm_access");
            if (access == null || !(access.get("roles") instanceof List<?> roles)) {
                return List.of();
            }
            return roles.stream()
                    .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                    .toList();
        });
        return converter;
    }
}
