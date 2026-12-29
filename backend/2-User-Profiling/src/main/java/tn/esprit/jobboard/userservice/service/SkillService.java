package tn.esprit.jobboard.userservice.service;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.jobboard.userservice.dto.SkillRequest;
import tn.esprit.jobboard.userservice.dto.SkillResponse;
import tn.esprit.jobboard.userservice.entity.Skill;
import tn.esprit.jobboard.userservice.exception.ConflictException;
import tn.esprit.jobboard.userservice.exception.ResourceNotFoundException;
import tn.esprit.jobboard.userservice.mapper.ProfileMapper;
import tn.esprit.jobboard.userservice.repository.SkillRepository;
import tn.esprit.jobboard.userservice.repository.UserProfileRepository;

import java.util.List;

@Service
@Transactional
public class SkillService {

    private final SkillRepository skillRepository;
    private final UserProfileRepository profileRepository;

    public SkillService(SkillRepository skillRepository, UserProfileRepository profileRepository) {
        this.skillRepository = skillRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> findAll() {
        return skillRepository.findAll(Sort.by("name")).stream().map(ProfileMapper::toResponse).toList();
    }

    public SkillResponse create(SkillRequest request) {
        String name = request.name().trim();
        if (skillRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A skill named " + name + " already exists");
        }
        return ProfileMapper.toResponse(skillRepository.save(new Skill(name, request.category())));
    }

    /** A skill used by at least one profile is kept: deleting it would change these profiles. */
    public void delete(Long id) {
        Skill skill = skillRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Skill", id));
        if (profileRepository.existsBySkillsSkillId(id)) {
            throw new ConflictException("The skill " + skill.getName() + " is used by at least one profile");
        }
        skillRepository.delete(skill);
    }
}
