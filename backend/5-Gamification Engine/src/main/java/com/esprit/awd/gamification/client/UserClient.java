package com.esprit.awd.gamification.client;

import com.esprit.awd.gamification.dto.UserProfile;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign vers MS2 (User / Profiling).
 * name = nom du service dans Eureka : aucune URL ni port ecrits en dur.
 */
@FeignClient(name = "user-service")
public interface UserClient {

    @GetMapping("/api/profiles/{id}")
    UserProfile findById(@PathVariable("id") Long id);
}
