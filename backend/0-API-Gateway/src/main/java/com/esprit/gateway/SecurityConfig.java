package com.esprit.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * La Gateway verifie le token de Keycloak (signature, emetteur, date) : sans token valide -> 401.
 * Elle le transmet ensuite au microservice, qui verifie le role -> 403.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

	@Bean
	public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
		return http
				// Le token est dans un header, pas dans un cookie : pas de risque CSRF
				.csrf(ServerHttpSecurity.CsrfSpec::disable)
				.authorizeExchange(exchange -> exchange
						// Le portail Swagger et la documentation de chaque microservice (/users/v3/api-docs...)
						.pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
								"/v3/api-docs/**", "/*/v3/api-docs").permitAll()
						.anyExchange().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
				.build();
	}
}
