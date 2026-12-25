package com.esprit.awd.gamification.repository;

import com.esprit.awd.gamification.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, Long> {
}
