package studentcardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;
import studentcardservice.client.UserClient;
@RestController
@RequestMapping("/api/cards")
@Tag(name = "Student Cards", description = "Student and teacher cards, QR code and Apple Wallet")
public class HelloController {

    @Value("${spring.application.name}")
    private String serviceName;

    @Value("${server.port}")
    private String port;

    @Operation(summary = "Hello student cards service")
    @GetMapping("/hello")
    public Map<String, Object> hello() {
        return Map.of(
                "message", "Hello student cards service",
                "service", serviceName,
                "port", port,
                "timestamp", LocalDateTime.now().toString()
        );
    }
    private final UserClient userClient;

    public HelloController(UserClient userClient) {
        this.userClient = userClient;
    }

    @Operation(summary = "Test: call the profile service through Feign")
    @GetMapping("/test-user-service")
    public String testUserService() {
        return userClient.hello();
    }
}