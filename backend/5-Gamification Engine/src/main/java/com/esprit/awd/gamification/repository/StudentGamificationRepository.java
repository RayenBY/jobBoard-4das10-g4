package com.esprit.awd.gamification.repository;

import com.esprit.awd.gamification.model.StudentGamification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StudentGamificationRepository extends JpaRepository<StudentGamification, Long> {

    Optional<StudentGamification> findByStudentId(Long studentId);

    boolean existsBySelectedAvatarId(Long avatarId);

    @Query("select coalesce(sum(s.totalPoints), 0) from StudentGamification s")
    long sumTotalPoints();

    List<StudentGamification> findTop10ByOrderByTotalPointsDesc();
}
