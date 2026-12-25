package studentcardservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

// name = the service name in Eureka (user-service, shown as USER-SERVICE)
@FeignClient(name = "user-service")
public interface UserClient {

    // the exact path of the profile service's controller
    @GetMapping("/api/users/hello")
    String hello();
}