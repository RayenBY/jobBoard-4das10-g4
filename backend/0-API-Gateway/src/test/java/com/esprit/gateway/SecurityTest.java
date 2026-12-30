package com.esprit.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Sans Keycloak ni Eureka : le token "bon" est accepte, tous les autres sont refuses. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "eureka.client.enabled=false")
class SecurityTest {

	@TestConfiguration
	static class FakeKeycloak {
		@Bean
		ReactiveJwtDecoder jwtDecoder() {
			return token -> token.equals("bon")
					? Mono.just(Jwt.withTokenValue(token).header("alg", "none").subject("student").build())
					: Mono.error(new BadJwtException("token invalide"));
		}
	}

	@Value("${local.server.port}")
	private int port;

	private int status(String path, String token) throws Exception {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
		if (token != null) {
			request.header("Authorization", "Bearer " + token);
		}
		return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
	}

	@Test
	void sansTokenLesApisRepondent401() throws Exception {
		for (String path : new String[]{"/api/cards/hello", "/api/users/hello", "/api/courses", "/api/ml-clustering/runs",
				"/api/gamification/levels", "/api/feedback/hello", "/api/scheduling/hello"}) {
			assertEquals(401, status(path, null), path);
		}
	}

	@Test
	void unMauvaisTokenEstRefuse() throws Exception {
		assertEquals(401, status("/api/skills", "faux"));
	}

	// 503 : le token est accepte et la route existe, mais aucun microservice n'est lance pendant le test
	@Test
	void avecUnTokenLaRequeteEstRoutee() throws Exception {
		assertEquals(503, status("/api/skills", "bon"));
		assertEquals(503, status("/api/clustering/hello", "bon"));
		assertEquals(503, status("/api/ml-clustering/runs", "bon"));
	}

	@Test
	void laDocumentationResteOuverte() throws Exception {
		assertEquals(200, status("/webjars/swagger-ui/index.html", null));
		assertEquals(200, status("/v3/api-docs/swagger-config", null));
		assertEquals(503, status("/users/v3/api-docs", null));
	}
}
