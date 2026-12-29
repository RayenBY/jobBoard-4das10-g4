package tn.esprit.jobboard.userservice.mapper;

import tn.esprit.jobboard.userservice.dto.InterestResponse;
import tn.esprit.jobboard.userservice.dto.ProfileRequest;
import tn.esprit.jobboard.userservice.dto.ProfileResponse;
import tn.esprit.jobboard.userservice.dto.ProfileSkillResponse;
import tn.esprit.jobboard.userservice.dto.SkillResponse;
import tn.esprit.jobboard.userservice.entity.Interest;
import tn.esprit.jobboard.userservice.entity.ProfileSkill;
import tn.esprit.jobboard.userservice.entity.Skill;
import tn.esprit.jobboard.userservice.entity.UserProfile;

import java.util.Comparator;
import java.util.UUID;

/** Converts between entities and DTOs. */
public final class ProfileMapper {

    private ProfileMapper() {
    }

    public static UserProfile toEntity(UUID accountId, ProfileRequest request) {
        UserProfile profile = new UserProfile(accountId);
        updateEntity(profile, request);
        return profile;
    }

    /** accountId is not updated: a profile always stays linked to the same account. */
    public static void updateEntity(UserProfile profile, ProfileRequest request) {
        profile.setFirstName(request.firstName());
        profile.setLastName(request.lastName());
        profile.setEmail(request.email());
        profile.setPhone(request.phone());
        profile.setBio(request.bio());
        profile.setAvatarUrl(request.avatarUrl());
        profile.setAcademicLevel(request.academicLevel());
        profile.setLearningStyle(request.learningStyle());
        profile.setWeeklyHours(request.weeklyHours());
    }

    public static ProfileResponse toResponse(UserProfile profile) {
        return new ProfileResponse(profile.getId(), profile.getAccountId(), profile.getFirstName(),
                profile.getLastName(), profile.getEmail(), profile.getPhone(), profile.getBio(),
                profile.getAvatarUrl(), profile.getAcademicLevel(), profile.getLearningStyle(),
                profile.getWeeklyHours(),
                profile.getSkills().stream().map(ProfileMapper::toResponse)
                        .sorted(Comparator.comparing(ProfileSkillResponse::name)).toList(),
                profile.getInterests().stream().map(ProfileMapper::toResponse)
                        .sorted(Comparator.comparing(InterestResponse::name)).toList());
    }

    public static ProfileSkillResponse toResponse(ProfileSkill profileSkill) {
        Skill skill = profileSkill.getSkill();
        return new ProfileSkillResponse(skill.getId(), skill.getName(), skill.getCategory(),
                profileSkill.getLevel(), profileSkill.getYearsOfPractice());
    }

    public static SkillResponse toResponse(Skill skill) {
        return new SkillResponse(skill.getId(), skill.getName(), skill.getCategory());
    }

    public static InterestResponse toResponse(Interest interest) {
        return new InterestResponse(interest.getId(), interest.getName(), interest.getCategory());
    }
}
