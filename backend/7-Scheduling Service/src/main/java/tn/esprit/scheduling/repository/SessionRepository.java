package tn.esprit.scheduling.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.scheduling.model.Session;

public interface SessionRepository extends JpaRepository<Session, Long> {
    List<Session> findByGroupId(Long groupId);
}
