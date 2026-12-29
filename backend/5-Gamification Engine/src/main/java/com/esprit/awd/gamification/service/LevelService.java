package com.esprit.awd.gamification.service;

import com.esprit.awd.gamification.dto.LevelRequest;
import com.esprit.awd.gamification.model.Level;
import com.esprit.awd.gamification.model.StudentGamification;
import com.esprit.awd.gamification.repository.LevelRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * CRUD des niveaux. Apres chaque changement, le niveau courant de tous les etudiants est recalcule
 * a partir de leur total de points.
 * Regle : le niveau de base (seuil 0) ne peut ni etre supprime ni changer de seuil,
 * pour que tout etudiant ait toujours un niveau.
 */
@Service
public class LevelService {

    private final LevelRepository levelRepository;
    private final StudentGamificationRepository studentRepository;

    public LevelService(LevelRepository levelRepository, StudentGamificationRepository studentRepository) {
        this.levelRepository = levelRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public Level getLevel(Long id) {
        return levelRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Niveau introuvable : " + id));
    }

    @Transactional
    public Level createLevel(LevelRequest request) {
        String name = request.name().trim();
        int points = request.requiredPoints();
        if (levelRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalStateException("Un niveau nomme \"" + name + "\" existe deja");
        }
        if (levelRepository.existsByRequiredPoints(points)) {
            throw new IllegalStateException("Un niveau avec le seuil " + points + " points existe deja");
        }
        Level level = levelRepository.save(new Level(name, points));
        recomputeStudentLevels();
        return level;
    }

    @Transactional
    public Level updateLevel(Long id, LevelRequest request) {
        Level level = getLevel(id);
        String name = request.name().trim();
        int points = request.requiredPoints();
        if (level.getRequiredPoints() == 0 && points != 0) {
            throw new IllegalStateException("Le niveau de base (0 point) doit garder le seuil 0");
        }
        if (levelRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalStateException("Un niveau nomme \"" + name + "\" existe deja");
        }
        if (levelRepository.existsByRequiredPointsAndIdNot(points, id)) {
            throw new IllegalStateException("Un niveau avec le seuil " + points + " points existe deja");
        }
        level.setName(name);
        level.setRequiredPoints(points);
        levelRepository.save(level);
        recomputeStudentLevels();
        return level;
    }

    @Transactional
    public void deleteLevel(Long id) {
        Level level = getLevel(id);
        if (level.getRequiredPoints() == 0) {
            throw new IllegalStateException("Le niveau de base (0 point) ne peut pas etre supprime");
        }
        levelRepository.delete(level);
        recomputeStudentLevels();
    }

    private void recomputeStudentLevels() {
        List<StudentGamification> students = studentRepository.findAll();
        for (StudentGamification student : students) {
            Long levelId = levelRepository
                    .findFirstByRequiredPointsLessThanEqualOrderByRequiredPointsDesc(student.getTotalPoints())
                    .map(Level::getId)
                    .orElse(null);
            student.setCurrentLevelId(levelId);
        }
        studentRepository.saveAll(students);
    }
}
