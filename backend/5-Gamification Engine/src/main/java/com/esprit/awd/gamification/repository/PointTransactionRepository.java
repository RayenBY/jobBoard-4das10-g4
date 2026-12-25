package com.esprit.awd.gamification.repository;

import com.esprit.awd.gamification.model.PointTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PointTransactionRepository extends JpaRepository<PointTransaction, Long> {

    List<PointTransaction> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    Page<PointTransaction> findByStudentId(Long studentId, Pageable pageable);

    boolean existsByEventId(String eventId);

    /** Pour chaque equipe ayant des transactions : [teamId, somme des points]. */
    @Query("select t.teamId, sum(t.points) from PointTransaction t where t.teamId is not null group by t.teamId")
    List<Object[]> sumPointsGroupedByTeam();

    /** Pour une equipe : [studentId, somme des points de cet etudiant dans l'equipe]. */
    @Query("select t.studentId, sum(t.points) from PointTransaction t where t.teamId = :teamId group by t.studentId")
    List<Object[]> sumPointsByStudentForTeam(@Param("teamId") Long teamId);

    /** Somme des points (positifs et negatifs) rattaches a une equipe ; 0 si aucune transaction. */
    @Query("select coalesce(sum(t.points), 0) from PointTransaction t where t.teamId = :teamId")
    long sumPointsByTeamId(@Param("teamId") Long teamId);
}
