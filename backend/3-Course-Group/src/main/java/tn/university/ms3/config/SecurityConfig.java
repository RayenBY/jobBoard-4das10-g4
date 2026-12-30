package tn.university.ms3.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final List<String> SKILLOOM_ROLES = List.of("STUDENT", "TUTOR", "ADMIN");

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            @Value("${ms3.security.swagger-public:false}") boolean swaggerPublic) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> {
                    authorize.requestMatchers(
                            new AntPathRequestMatcher("/actuator/health", HttpMethod.GET.name()),
                            new AntPathRequestMatcher("/actuator/health/**", HttpMethod.GET.name()))
                            .permitAll();
                    authorize.requestMatchers(new AntPathRequestMatcher(
                            "/actuator/prometheus", HttpMethod.GET.name())).permitAll();
                    if (swaggerPublic) {
                        authorize.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
                                .permitAll();
                    }
                    authorize.requestMatchers(HttpMethod.POST, "/api/courses")
                            .hasAnyRole("TUTOR", "ADMIN");
                    authorize.requestMatchers(HttpMethod.PUT, "/api/courses/*")
                            .hasAnyRole("TUTOR", "ADMIN");
                    authorize.requestMatchers(HttpMethod.DELETE, "/api/courses/*")
                            .hasAnyRole("TUTOR", "ADMIN");
                    authorize.requestMatchers(HttpMethod.PUT, "/api/groups/*/members")
                            .hasAnyRole("TUTOR", "ADMIN");
                    authorize.requestMatchers(HttpMethod.POST, "/api/groups/*/publish")
                            .hasAnyRole("TUTOR", "ADMIN");
                    authorize.requestMatchers(HttpMethod.POST, "/api/enrollments/*/complete")
                            .hasAnyRole("TUTOR", "ADMIN");
                    authorize.requestMatchers(HttpMethod.POST, "/api/courses/*/group-generation-requests")
                            .hasRole("TUTOR");
                    authorize.requestMatchers(HttpMethod.POST, "/api/group-generation-requests/*/groups")
                            .hasRole("TUTOR");
                    authorize.requestMatchers(HttpMethod.GET, "/api/group-generation-requests/**")
                            .hasRole("TUTOR");
                    authorize.requestMatchers("/api/**")
                            .hasAnyRole(SKILLOOM_ROLES.toArray(String[]::new));
                    authorize.anyRequest().authenticated();
                })
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::realmRoleAuthorities);
        return converter;
    }

    private Collection<GrantedAuthority> realmRoleAuthorities(Jwt jwt) {
        Object realmAccessClaim = jwt.getClaims().get("realm_access");
        if (!(realmAccessClaim instanceof Map<?, ?> realmAccess)) {
            return List.of();
        }

        Object rolesClaim = realmAccess.get("roles");
        if (!(rolesClaim instanceof Collection<?> roles)) {
            return List.of();
        }

        return roles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(SKILLOOM_ROLES::contains)
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}
