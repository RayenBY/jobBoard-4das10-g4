package tn.university.ms3.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service")
public interface Ms2HelloClient {

    @GetMapping("/api/users/hello")
    String getHello();

    @GetMapping("/api/profiles/{id}")
    void verifyProfile(@PathVariable("id") Long id);
}
