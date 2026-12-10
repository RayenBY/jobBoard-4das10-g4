package tn.esprit.scheduling.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "group-feedback-service")
public interface GroupFeedbackClient {

    @GetMapping("/api/feedback/hello")
    String hello();
}