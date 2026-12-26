package studentcardservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// name = the service name in Eureka. url: empty = use Eureka, otherwise call that address
@FeignClient(name = "user-service", url = "${user-service.url:}")
public interface UserClient {

    @GetMapping("/api/profiles/{id}")
    UserProfile findById(@PathVariable("id") String id);
}
