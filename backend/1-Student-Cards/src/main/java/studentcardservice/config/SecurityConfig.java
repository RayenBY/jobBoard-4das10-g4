package studentcardservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

@Configuration
@EnableMethodSecurity // turns on @PreAuthorize
public class SecurityConfig {

    // the Keycloak client whose roles we read
    @Value("${keycloak.client-id}")
    private String clientId;

    // Who may call what. The first matching line wins
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable()) // no cookies, so no CSRF
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/cards/hello", "/api/cards/wallet/*", "/photos/**",
                                "/actuator/health/**", "/actuator/info", "/actuator/prometheus",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/cards/programs", "/api/cards/programs/*").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/cards/search").hasRole("ADMIN")
                        // one card: @PreAuthorize in CardRestApi also lets the owner in
                        .requestMatchers(HttpMethod.GET, "/api/cards/{id}").authenticated()
                        .anyRequest().hasRole("ADMIN"))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(keycloakRoles())))
                .build();
    }

    // Reads the roles from the token. The workshop creates them on the client (resource_access),
    // the team realm creates them on the realm (realm_access): both are accepted
    private JwtAuthenticationConverter keycloakRoles() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> clients = jwt.getClaimAsMap("resource_access");
            Object thisClient = clients == null ? null : clients.get(clientId);
            return Stream.concat(
                            roles(jwt.getClaimAsMap("realm_access")),
                            roles(thisClient))
                    // "admin" becomes ROLE_ADMIN, which is what Spring expects
                    .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase(Locale.ROOT)))
                    .toList();
        });
        return converter;
    }

    // The "roles" list inside one part of the token, empty if there is none
    private static Stream<String> roles(Object part) {
        if (part instanceof Map<?, ?> map && map.get("roles") instanceof List<?> roles) {
            return roles.stream().map(String::valueOf);
        }
        return Stream.empty();
    }
}
