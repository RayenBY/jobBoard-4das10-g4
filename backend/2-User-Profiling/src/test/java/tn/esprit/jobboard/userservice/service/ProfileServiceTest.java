package tn.esprit.jobboard.userservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import tn.esprit.jobboard.userservice.dto.ProfileRequest;
import tn.esprit.jobboard.userservice.dto.ProfileSkillRequest;
import tn.esprit.jobboard.userservice.dto.ProfileSkillsRequest;
import tn.esprit.jobboard.userservice.entity.LearningStyle;
import tn.esprit.jobboard.userservice.entity.UserProfile;
import tn.esprit.jobboard.userservice.exception.BadRequestException;
import tn.esprit.jobboard.userservice.exception.ConflictException;
import tn.esprit.jobboard.userservice.exception.ResourceNotFoundException;
import tn.esprit.jobboard.userservice.repository.InterestRepository;
import tn.esprit.jobboard.userservice.repository.SkillRepository;
import tn.esprit.jobboard.userservice.repository.UserProfileRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests: the repositories are mocks, no Spring and no database. */
@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private UserProfileRepository profileRepository;
    @Mock
    private SkillRepository skillRepository;
    @Mock
    private InterestRepository interestRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @InjectMocks
    private ProfileService profileService;

    private static ProfileRequest request(UUID accountId) {
        return new ProfileRequest(accountId, "Lina", "Trabelsi", "lina@example.com", null, null, null,
                "4eme annee", LearningStyle.VISUAL, 10);
    }

    @Test
    void createRefusesASecondProfileForTheSameAccount() {
        UUID accountId = UUID.randomUUID();
        when(profileRepository.existsByAccountId(accountId)).thenReturn(true);

        assertThatThrownBy(() -> profileService.create(request(accountId))).isInstanceOf(ConflictException.class);
        verify(profileRepository, never()).save(any());
    }

    @Test
    void findByIdThrowsWhenTheProfileDoesNotExist() {
        when(profileRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileService.findById(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateNeverChangesTheAccount() {
        UUID accountId = UUID.randomUUID();
        UserProfile profile = new UserProfile(accountId);
        when(profileRepository.findById(1L)).thenReturn(Optional.of(profile));
        when(profileRepository.saveAndFlush(profile)).thenReturn(profile);

        var updated = profileService.update(1L, request(UUID.randomUUID()));

        assertThat(updated.accountId()).isEqualTo(accountId);
        assertThat(updated.firstName()).isEqualTo("Lina");
    }

    @Test
    void updateSkillsRefusesTheSameSkillTwice() {
        when(profileRepository.findById(1L)).thenReturn(Optional.of(new UserProfile(UUID.randomUUID())));
        var skills = new ProfileSkillsRequest(List.of(
                new ProfileSkillRequest(5L, 2, 1), new ProfileSkillRequest(5L, 4, 1)));

        assertThatThrownBy(() -> profileService.updateSkills(1L, skills)).isInstanceOf(BadRequestException.class);
        verify(profileRepository, never()).saveAndFlush(any());
    }
}
