package com.esprit.awd.gamification.repository;

import com.esprit.awd.gamification.model.ActionRecord;
import com.esprit.awd.gamification.model.ActionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActionRecordRepository extends JpaRepository<ActionRecord, Long> {

    long countByStudentIdAndActionType(Long studentId, ActionType actionType);

    long countByActionType(ActionType actionType);

    boolean existsByEventId(String eventId);

    List<ActionRecord> findByStudentIdOrderByCreatedAtDesc(Long studentId);
}
