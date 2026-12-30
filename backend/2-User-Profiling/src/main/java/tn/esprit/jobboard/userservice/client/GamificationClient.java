package tn.esprit.jobboard.userservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Synchronous call to Gamification (MS5), found by its name in Eureka. FeignAuthConfig adds the token of the user. */
@FeignClient(name = "gamification-service")
public interface GamificationClient {

    /** studentId = id of the profile. 404 if the student has no points yet. */
    @GetMapping("/api/gamification/students/{studentId}")
    GamificationStudent findStudent(@PathVariable("studentId") Long studentId);
}
