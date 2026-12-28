package tn.esprit.scheduling.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.scheduling.model.Deadline;

public interface DeadlineRepository extends JpaRepository<Deadline, Long> {
    List<Deadline> findByGroupId(Long groupId);
}
