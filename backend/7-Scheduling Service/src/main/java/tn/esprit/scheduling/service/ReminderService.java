package tn.esprit.scheduling.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.model.Reminder;
import tn.esprit.scheduling.repository.DeadlineRepository;
import tn.esprit.scheduling.repository.ReminderRepository;
import tn.esprit.scheduling.repository.SessionRepository;

@Service
@RequiredArgsConstructor
public class ReminderService {

    private final ReminderRepository reminderRepository;
    private final SessionRepository sessionRepository;
    private final DeadlineRepository deadlineRepository;

    public List<Reminder> findAll(Long userId) {
        return userId == null ? reminderRepository.findAll() : reminderRepository.findByUserId(userId);
    }

    public Reminder findById(Long id) {
        return reminderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder " + id + " not found"));
    }

    public Reminder create(Reminder reminder) {
        reminder.setId(null);
        reminder.setSent(false);
        check(reminder);
        return reminderRepository.save(reminder);
    }

    public Reminder update(Long id, Reminder reminder) {
        findById(id);
        reminder.setId(id);
        check(reminder);
        return reminderRepository.save(reminder);
    }

    public void delete(Long id) {
        findById(id);
        reminderRepository.deleteById(id);
    }

    // A reminder belongs to a Session OR a Deadline, and comes before it
    private void check(Reminder r) {
        if ((r.getSessionId() != null) == (r.getDeadlineId() != null)) {
            throw new IllegalArgumentException("Give exactly one of sessionId or deadlineId");
        }
        LocalDateTime limit;
        if (r.getSessionId() != null) {
            limit = sessionRepository.findById(r.getSessionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Session " + r.getSessionId() + " not found"))
                    .getStartAt(); // null while the session has no date
        } else {
            limit = deadlineRepository.findById(r.getDeadlineId())
                    .orElseThrow(() -> new ResourceNotFoundException("Deadline " + r.getDeadlineId() + " not found"))
                    .getDueAt();
        }
        if (limit != null && !r.getRemindAt().isBefore(limit)) {
            throw new IllegalArgumentException("remindAt must be before " + limit);
        }
    }
}
