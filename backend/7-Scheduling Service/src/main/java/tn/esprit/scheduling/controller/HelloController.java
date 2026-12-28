package tn.esprit.scheduling.controller;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tn.esprit.scheduling.feignClient.GroupFeedbackClient;

@RestController
@RequestMapping("/api/scheduling")
public class HelloController {

    @Value("${spring.application.name}")
    private String serviceName;

    private final GroupFeedbackClient groupFeedbackClient;

    public HelloController(GroupFeedbackClient groupFeedbackClient) {
        this.groupFeedbackClient = groupFeedbackClient;
    }

    @GetMapping("/hello")
    public Map<String, Object> hello() {
        return Map.of(
                "message", "Hello from Scheduling Microservice (MS7)",
                "service", serviceName,
                "timestamp", LocalDateTime.now().toString());
    }

    @GetMapping("/feedback/hello")
    public String helloFromFeedback() {
        return groupFeedbackClient.hello();
    }
}
