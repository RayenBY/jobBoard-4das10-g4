package com.awd.feedback.service;

import com.awd.feedback.client.GamificationClient;
import com.awd.feedback.dto.StudentProfileDto;
import org.springframework.stereotype.Service;

@Service
public class FeedbackService {

    private final GamificationClient gamificationClient;

    public FeedbackService(GamificationClient gamificationClient) {
        this.gamificationClient = gamificationClient;
    }

    // Profil de gamification d'un etudiant, demande a MS5 (appel synchrone)
    public StudentProfileDto getStudentProfile(Long studentId) {
        return gamificationClient.findStudent(studentId);
    }

    // Appel synchrone de MS6 vers le hello de MS5
    public String getGamificationHello() {
        return gamificationClient.hello();
    }
}