package tn.esprit.jobboard.userservice.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** OpenFeign: sends the token of the user to the other microservices too. */
@Configuration
public class FeignAuthConfig {

    @Bean
    public RequestInterceptor forwardToken() {
        return request -> {
            if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken user) {
                request.header(HttpHeaders.AUTHORIZATION, "Bearer " + user.getToken().getTokenValue());
            }
        };
    }
}
