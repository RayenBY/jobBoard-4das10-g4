package tn.esprit.jobboard.userservice.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.jobboard.userservice.dto.ProfileInterestsRequest;
import tn.esprit.jobboard.userservice.dto.ProfileRequest;
import tn.esprit.jobboard.userservice.dto.ProfileResponse;
import tn.esprit.jobboard.userservice.dto.ProfileSkillRequest;
import tn.esprit.jobboard.userservice.dto.ProfileSkillsRequest;
import tn.esprit.jobboard.userservice.entity.Interest;
import tn.esprit.jobboard.userservice.entity.ProfileSkill;
import tn.esprit.jobboard.userservice.entity.Skill;
import tn.esprit.jobboard.userservice.entity.UserProfile;
import tn.esprit.jobboard.userservice.event.ProfileUpdatedEvent;
import tn.esprit.jobboard.userservice.exception.BadRequestException;
import tn.esprit.jobboard.userservice.exception.ConflictException;
import tn.esprit.jobboard.userservice.exception.ResourceNotFoundException;
import tn.esprit.jobboard.userservice.mapper.ProfileMapper;
import tn.esprit.jobboard.userservice.repository.InterestRepository;
import tn.esprit.jobboard.userservice.repository.SkillRepository;
import tn.esprit.jobboard.userservice.repository.UserProfileRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class ProfileService {

    private final UserProfileRepository profileRepository;
    private final SkillRepository skillRepository;
    private final InterestRepository interestRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ProfileService(UserProfileRepository profileRepository, SkillRepository skillRepository,
                          InterestRepository interestRepository, ApplicationEventPublisher eventPublisher) {
        this.profileRepository = profileRepository;
        this.skillRepository = skillRepository;
        this.interestRepository = interestRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<ProfileResponse> findAll() {
        return profileRepository.findAll().stream().map(ProfileMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProfileResponse> findByIds(List<Long> ids) {
        return profileRepository.findAllById(ids).stream().map(ProfileMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProfileResponse findById(Long id) {
        return ProfileMapper.toResponse(getProfile(id));
    }

    /** From the Keycloak account (the "sub" of the token) to the profile and its numeric id. */
    @Transactional(readOnly = true)
    public ProfileResponse findByAccountId(UUID accountId) {
        return profileRepository.findByAccountId(accountId).map(ProfileMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("This account has no profile"));
    }

    /** accountId is the Keycloak account of the user, read from the token. */
    public ProfileResponse create(UUID accountId, ProfileRequest request) {
        if (profileRepository.existsByAccountId(accountId)) {
            throw new ConflictException("A profile for account " + accountId + " already exists");
        }
        UserProfile saved = profileRepository.save(ProfileMapper.toEntity(accountId, request));
        return ProfileMapper.toResponse(saved);
    }

    public ProfileResponse update(Long id, ProfileRequest request) {
        UserProfile profile = getProfile(id);
        ProfileMapper.updateEntity(profile, request);
        UserProfile saved = profileRepository.saveAndFlush(profile);
        // Sent to RabbitMQ by ProfileEventPublisher, once the transaction is committed
        eventPublisher.publishEvent(new ProfileUpdatedEvent(UUID.randomUUID().toString(), saved.getId(),
                saved.getFirstName(), saved.getLastName(), saved.getAvatarUrl()));
        return ProfileMapper.toResponse(saved);
    }

    /** The given list replaces the current one: other skills are removed from the profile. */
    public ProfileResponse updateSkills(Long id, ProfileSkillsRequest request) {
        UserProfile profile = getProfile(id);

        Set<Long> skillIds = new HashSet<>();
        for (ProfileSkillRequest item : request.skills()) {
            if (!skillIds.add(item.skillId())) {
                throw new BadRequestException("Skill " + item.skillId() + " is given more than once");
            }
        }

        profile.getSkills().removeIf(current -> !skillIds.contains(current.getSkill().getId()));
        for (ProfileSkillRequest item : request.skills()) {
            ProfileSkill profileSkill = profile.getSkills().stream()
                    .filter(current -> current.getSkill().getId().equals(item.skillId()))
                    .findFirst()
                    .orElseGet(() -> addSkill(profile, item.skillId()));
            profileSkill.setLevel(item.level());
            profileSkill.setYearsOfPractice(item.yearsOfPractice() == null ? 0 : item.yearsOfPractice());
        }
        return ProfileMapper.toResponse(profileRepository.saveAndFlush(profile));
    }

    /** The given list replaces the current one: other interests are removed from the profile. */
    public ProfileResponse updateInterests(Long id, ProfileInterestsRequest request) {
        UserProfile profile = getProfile(id);

        Set<Interest> interests = new HashSet<>();
        for (Long interestId : request.interestIds()) {
            interests.add(interestRepository.findById(interestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Interest", interestId)));
        }
        profile.getInterests().clear();
        profile.getInterests().addAll(interests);
        return ProfileMapper.toResponse(profileRepository.saveAndFlush(profile));
    }

    /** The skills and interests of the profile are removed with it, the catalogues are not changed. */
    public void delete(Long id) {
        profileRepository.delete(getProfile(id));
    }

    /** Used by @PreAuthorize. An unknown profile is not refused here: the method called next answers 404. */
    @Transactional(readOnly = true)
    public boolean isOwner(Long id, String accountId) {
        return profileRepository.findById(id)
                .map(profile -> profile.getAccountId().toString().equals(accountId))
                .orElse(true);
    }

    private ProfileSkill addSkill(UserProfile profile, Long skillId) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill", skillId));
        ProfileSkill profileSkill = new ProfileSkill(profile, skill);
        profile.getSkills().add(profileSkill);
        return profileSkill;
    }

    private UserProfile getProfile(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Profile", id));
    }
}
