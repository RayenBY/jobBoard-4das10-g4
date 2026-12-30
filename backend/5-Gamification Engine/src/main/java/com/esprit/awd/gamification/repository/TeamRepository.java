package com.esprit.awd.gamification.repository;

import com.esprit.awd.gamification.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {

    /** Equipe portant ce nom (sans tenir compte des majuscules) ; la plus ancienne si plusieurs. */
    Optional<Team> findFirstByNameIgnoreCaseOrderByIdAsc(String name);
}
