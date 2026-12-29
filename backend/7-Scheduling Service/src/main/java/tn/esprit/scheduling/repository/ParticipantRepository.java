package tn.esprit.scheduling.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.scheduling.model.Participant;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {
    List<Participant> findBySessionId(Long sessionId);
    boolean existsBySessionIdAndUserId(Long sessionId, Long userId);
    long countBySessionId(Long sessionId);
    void deleteBySessionId(Long sessionId);
}
