package tn.university.ms3.controller;

import tn.university.ms3.client.Ms2HelloClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api")
public class CommunicationController {

    private final Ms2HelloClient ms2HelloClient;

    public CommunicationController(Ms2HelloClient ms2HelloClient) {
        this.ms2HelloClient = ms2HelloClient;
    }

    @GetMapping("/hello")
    public String testCommunication() {
        return ms2HelloClient.getHello();
    }
}