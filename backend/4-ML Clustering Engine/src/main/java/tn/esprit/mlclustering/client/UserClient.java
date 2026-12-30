package tn.esprit.mlclustering.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/** MS2, found in Eureka by its name. The token is a parameter: the calculation runs after the end of the request. */
// url: empty = use Eureka, otherwise call that address
@FeignClient(name = "user-service", url = "${user-service.url:}")
public interface UserClient {

    @GetMapping("/api/profiles")
    List<ProfileDTO> findByIds(@RequestParam("ids") List<Long> ids,
                               @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);
}
