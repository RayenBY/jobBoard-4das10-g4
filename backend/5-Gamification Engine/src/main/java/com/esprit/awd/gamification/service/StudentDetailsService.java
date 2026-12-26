package com.esprit.awd.gamification.service;

import com.esprit.awd.gamification.client.UserClient;
import com.esprit.awd.gamification.dto.StudentProfileResponse;
import com.esprit.awd.gamification.dto.StudentWithProfile;
import com.esprit.awd.gamification.dto.UserProfile;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

@Service
public class StudentDetailsService {

    private final UserClient userClient;
    private final GamificationService gamificationService;

    public StudentDetailsService(UserClient userClient, GamificationService gamificationService) {
        this.userClient = userClient;
        this.gamificationService = gamificationService;
    }

    /**
     * Appelle d'abord MS2 (404 si le profil n'existe pas, 503 si MS2 est arrete), puis lit la base locale.
     * Un etudiant connu de MS2 mais sans point renvoie gamification = null.
     */
    public StudentWithProfile getStudentWithProfile(Long studentId) {
        UserProfile user = userClient.findById(studentId);
        StudentProfileResponse gamification;
        try {
            gamification = gamificationService.getProfile(studentId);
        } catch (NoSuchElementException e) {
            gamification = null;
        }
        return new StudentWithProfile(user, gamification);
    }
}
