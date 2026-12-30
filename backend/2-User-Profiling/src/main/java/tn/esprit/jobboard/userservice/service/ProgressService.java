package tn.esprit.jobboard.userservice.service;

import feign.FeignException;
import org.springframework.stereotype.Service;
import tn.esprit.jobboard.userservice.client.GamificationClient;
import tn.esprit.jobboard.userservice.client.GamificationStudent;
import tn.esprit.jobboard.userservice.dto.ProfileResponse;
import tn.esprit.jobboard.userservice.dto.ProgressResponse;

import java.util.List;

/** The profile (MS2) with the points, level and badges of the learner (Gamification). */
@Service
public class ProgressService {

    private final ProfileService profileService;
    private final GamificationClient gamificationClient;

    public ProgressService(ProfileService profileService, GamificationClient gamificationClient) {
        this.profileService = profileService;
        this.gamificationClient = gamificationClient;
    }

    // Not @Transactional: no database connection is held while waiting for Gamification
    public ProgressResponse findByProfileId(Long id) {
        ProfileResponse profile = profileService.findById(id); // 404 if unknown: Gamification is not called
        GamificationStudent student = findStudent(id);
        return new ProgressResponse(id, profile.firstName(), profile.lastName(), student.totalPoints(),
                student.level() == null ? null : student.level().name(),
                student.badges() == null ? List.of()
                        : student.badges().stream().map(GamificationStudent.Badge::name).toList());
    }

    private GamificationStudent findStudent(Long id) {
        try {
            return gamificationClient.findStudent(id);
        } catch (FeignException.NotFound e) {
            // Gamification only knows a student after the first points: this is not an error
            return new GamificationStudent(0, null, List.of());
        }
    }
}
