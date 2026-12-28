package tn.esprit.scheduling.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.scheduling.model.Session;
import tn.esprit.scheduling.model.SessionType;

public interface SessionRepository extends JpaRepository<Session, Long> {
    List<Session> findByGroupId(Long groupId);
    Optional<Session> findFirstByGroupIdAndType(Long groupId, SessionType type);
}