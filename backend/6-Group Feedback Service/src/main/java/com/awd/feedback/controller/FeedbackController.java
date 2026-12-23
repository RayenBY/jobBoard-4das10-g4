package com.awd.feedback.controller;

import com.awd.feedback.service.FeedbackService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    // Appel synchrone MS6 -> MS5 (hello)
    @GetMapping(value = "/gamification/hello", produces = "text/plain;charset=UTF-8")
    public String gamificationHello() {
        return "Hello, je suis MS6 Group Feedback. Reponse de MS5 : " + feedbackService.getGamificationHello();
    }

    // Le controller ne connait pas MS5 : il passe par le service
    @GetMapping(value = "/gamification/{studentId}", produces = "application/json")
    public String getStudentProfile(@PathVariable("studentId") Long studentId) {
        return feedbackService.getStudentProfile(studentId);
    }
}