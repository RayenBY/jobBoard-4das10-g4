package tn.esprit.jobboard.userservice.service;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.jobboard.userservice.dto.SkillRequest;
import tn.esprit.jobboard.userservice.dto.SkillResponse;
import tn.esprit.jobboard.userservice.entity.Skill;
import tn.esprit.jobboard.userservice.exception.ConflictException;
import tn.esprit.jobboard.userservice.mapper.ProfileMapper;
import tn.esprit.jobboard.userservice.repository.SkillRepository;

import java.util.List;

@Service
@Transactional
public class SkillService {

    private final SkillRepository skillRepository;

    public SkillService(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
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
}
