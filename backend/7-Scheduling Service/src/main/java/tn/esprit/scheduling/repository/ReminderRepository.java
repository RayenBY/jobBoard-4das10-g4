package tn.esprit.scheduling.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.scheduling.model.Reminder;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {
    List<Reminder> findByUserId(Long userId);
    void deleteBySessionId(Long sessionId);
    void deleteByDeadlineId(Long deadlineId);
}
