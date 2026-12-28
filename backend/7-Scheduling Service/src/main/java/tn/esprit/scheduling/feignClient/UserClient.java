package tn.esprit.scheduling.feignClient;

import java.util.Collection;
import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import tn.esprit.scheduling.dto.ProfileDto;

// name = MS2's name in Eureka: no URL, no port
@FeignClient(name = "user-service")
public interface UserClient {

    @GetMapping("/api/profiles")
    List<ProfileDto> findByIds(@RequestParam("ids") Collection<Long> ids);
}