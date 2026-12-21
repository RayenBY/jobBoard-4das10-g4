package com.awd.feedback.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/feedback")
@Tag(name = "Group Feedback", description = "Microservice 6 - sondages anonymes et suivi des groupes")
public class HelloController {

    @Value("${server.port}")
    private String port;

    @Operation(summary = "Message de bienvenue", description = "Renvoie un message et le port de l'instance qui repond")
    @GetMapping("/hello")
    public String hello() {
        return "Hello, je suis le microservice 6 : Group Feedback (instance port " + port + ")";
    }
}