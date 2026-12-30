package com.esprit.awd.gamification.repository;

import com.esprit.awd.gamification.model.TeamBonus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TeamBonusRepository extends JpaRepository<TeamBonus, Long> {

    boolean existsByEventId(String eventId);

    /** Somme des bonus d'une equipe ; 0 si aucun. */
    @Query("select coalesce(sum(b.points), 0) from TeamBonus b where b.teamId = :teamId")
    long sumPointsByTeamId(@Param("teamId") Long teamId);

    /** Pour chaque equipe ayant des bonus : [teamId, somme des bonus]. */
    @Query("select b.teamId, sum(b.points) from TeamBonus b group by b.teamId")
    List<Object[]> sumPointsGroupedByTeam();
}
