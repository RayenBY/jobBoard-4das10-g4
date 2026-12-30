package com.esprit.awd.gamification.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Securite de MS5 : MS5 est un "resource server" Keycloak (realm jobboard). Chaque requete doit porter
 * un jeton JWT (en-tete Authorization: Bearer ...) ; sans jeton : 401, avec un role insuffisant : 403.
 *
 * Roles du realm : ADMIN, TUTOR, STUDENT (lus dans realm_access.roles du jeton).
 * - Lecture (GET) : tout utilisateur connecte.
 * - Points et actions (POST /points, POST /actions) : TUTOR ou ADMIN.
 * - Choix de son avatar (PUT /students/{id}/avatar) : STUDENT ou ADMIN.
 * - Equipes : creation et modification TUTOR ou ADMIN, suppression ADMIN.
 * - Catalogue (badges, niveaux, avatars : creation, modification, suppression) : ADMIN.
 * Les evenements RabbitMQ ne passent pas par HTTP : ils ne sont pas concernes.
 */
@Configuration
public class SecurityConfig {

    private static final String API = "/api/gamification";

    private static final PathPatternRequestMatcher.Builder PATHS = PathPatternRequestMatcher.withDefaults();

    private static RequestMatcher path(String pattern) {
        return PATHS.matcher(pattern);
    }

    private static RequestMatcher path(HttpMethod method, String pattern) {
        return PATHS.matcher(method, pattern);
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http,
                                    @Value("${gamification.security.enabled:true}") boolean enabled) throws Exception {
        http.csrf(csrf -> csrf.disable()) // API sans session : pas de cookie a proteger
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.frameOptions(f -> f.sameOrigin())); // console H2

        if (!enabled) {
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }

        http.authorizeHttpRequests(auth -> {
            // Public : test, sante, metriques Prometheus, documentation Swagger, console H2
            auth.requestMatchers(
                    path(API + "/hello"),
                    path("/actuator/health/**"),
                    path("/actuator/prometheus"),
                    path("/v3/api-docs/**"),
                    path("/swagger-ui/**"),
                    path("/swagger-ui.html"),
                    path("/h2-console/**"),
                    path("/error")).permitAll();

            auth.requestMatchers(path(HttpMethod.POST, API + "/points"),
                    path(HttpMethod.POST, API + "/actions")).hasAnyRole("TUTOR", "ADMIN");

            auth.requestMatchers(path(HttpMethod.PUT, API + "/students/*/avatar/**")).hasAnyRole("STUDENT", "ADMIN");

            auth.requestMatchers(path(HttpMethod.POST, API + "/teams"),
                    path(HttpMethod.PUT, API + "/teams/*")).hasAnyRole("TUTOR", "ADMIN");
            auth.requestMatchers(path(HttpMethod.DELETE, API + "/teams/*")).hasRole("ADMIN");

            // Catalogue : badges, niveaux, avatars (ecriture reservee a l'administrateur)
            for (String catalogue : List.of("/badges/**", "/levels/**", "/avatars/**")) {
                auth.requestMatchers(path(HttpMethod.POST, API + catalogue),
                        path(HttpMethod.PUT, API + catalogue),
                        path(HttpMethod.DELETE, API + catalogue)).hasRole("ADMIN");
            }

            auth.requestMatchers(path(HttpMethod.GET, API + "/**")).authenticated();
            auth.anyRequest().authenticated();
        });

        http.oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(keycloakConverter())));
        return http.build();
    }

    /** Keycloak met les roles dans realm_access.roles ; Spring attend des autorites ROLE_xxx. */
    private static JwtAuthenticationConverter keycloakConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        return converter;
    }

    public static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Map<String, Object> access = jwt.getClaimAsMap("realm_access");
        if (access == null || !(access.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        List<GrantedAuthority> authorities = new ArrayList<>();
        for (Object role : roles) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        return authorities;
    }
}
