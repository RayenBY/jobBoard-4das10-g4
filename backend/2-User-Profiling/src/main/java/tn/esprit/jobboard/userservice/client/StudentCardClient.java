package tn.esprit.jobboard.userservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Declarative HTTP client to the Student Cards microservice.
 * name = the service name registered in Eureka: no host or port here,
 * Eureka + Spring Cloud LoadBalancer resolve it to an instance (e.g. localhost:8081).
 */
@FeignClient(name = "student-card-service")
public interface StudentCardClient {

    // Must be the exact path exposed by the Student Cards controller
    @GetMapping("/api/cards/hello")
    String hello();
}