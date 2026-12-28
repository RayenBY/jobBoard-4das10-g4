package com.awd.feedback.client;

import com.awd.feedback.dto.StudentProfileDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// name = nom du service dans Eureka, sans URL ni port
@FeignClient(name = "gamification-service")
public interface GamificationClient {

    @GetMapping("/api/gamification/hello")
    String hello();

    @GetMapping("/api/gamification/students/{studentId}")
    StudentProfileDto findStudent(@PathVariable("studentId") Long studentId);
}