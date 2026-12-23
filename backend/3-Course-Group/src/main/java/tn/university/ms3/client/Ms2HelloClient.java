package tn.university.ms3.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
@FeignClient(name = "user-service")
public interface Ms2HelloClient {

    @GetMapping("/api/users/hello")
    String getHello();
}