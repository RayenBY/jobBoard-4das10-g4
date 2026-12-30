package tn.university.ms3.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.university.ms3.config.FeignAuthConfig;

@FeignClient(name = "user-service", configuration = FeignAuthConfig.class)
public interface Ms2HelloClient {

    @GetMapping("/api/users/hello")
    String getHello();

    @GetMapping("/api/profiles/{id}")
    void verifyProfile(@PathVariable("id") Long id);

    /** Profile of the account of the token: links the "sub" of Keycloak to the numeric id. */
    @GetMapping("/api/profiles/me")
    ProfileDto getMyProfile();

    record ProfileDto(Long id, String accountId) {
    }
}
