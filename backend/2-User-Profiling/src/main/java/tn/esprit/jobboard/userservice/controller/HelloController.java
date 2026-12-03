package tn.esprit.jobboard.userservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "User Profiling", description = "Microservice 2 - profils, interets, competences et styles d'apprentissage")
public class HelloController {

    // Port of the instance that answers: shows the Gateway load balancing (8082 / 8092)
    @Value("${server.port}")
    private String port;

    @Operation(summary = "Message de test", description = "Renvoie un message et le port de l'instance qui repond")
    @ApiResponse(responseCode = "200", description = "Service operationnel")
    @GetMapping("/hello")
    public String hello() {
        return "hello microservice (instance port " + port + ")";
    }
}
