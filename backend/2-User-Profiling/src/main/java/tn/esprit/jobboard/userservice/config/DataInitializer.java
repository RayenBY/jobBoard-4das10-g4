package tn.esprit.jobboard.userservice.config;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import tn.esprit.jobboard.userservice.entity.Interest;
import tn.esprit.jobboard.userservice.entity.Skill;
import tn.esprit.jobboard.userservice.repository.InterestRepository;
import tn.esprit.jobboard.userservice.repository.SkillRepository;

import java.util.List;

/**
 * Fills the catalogues at the first start, only when their tables are empty.
 * PostConstruct: done before the service accepts its first request.
 */
@Component
public class DataInitializer {

    private final SkillRepository skillRepository;
    private final InterestRepository interestRepository;

    public DataInitializer(SkillRepository skillRepository, InterestRepository interestRepository) {
        this.skillRepository = skillRepository;
        this.interestRepository = interestRepository;
    }

    @PostConstruct
    public void fillCatalogues() {
        if (skillRepository.count() == 0) {
            skillRepository.saveAll(List.of(
                    new Skill("Java", "Programmation"),
                    new Skill("Python", "Programmation"),
                    new Skill("SQL", "Bases de donnees"),
                    new Skill("Angular", "Web"),
                    new Skill("Communication", "Soft skills")));
        }
        if (interestRepository.count() == 0) {
            interestRepository.saveAll(List.of(
                    new Interest("Intelligence artificielle", "Informatique"),
                    new Interest("Developpement web", "Informatique"),
                    new Interest("Cybersecurite", "Informatique"),
                    new Interest("Design", "Creation"),
                    new Interest("Entrepreneuriat", "Business")));
        }
    }
}
