package tn.esprit.scheduling.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.model.Deadline;
import tn.esprit.scheduling.model.DeadlineStatus;
import tn.esprit.scheduling.repository.DeadlineRepository;
import tn.esprit.scheduling.repository.ReminderRepository;

@Service
@RequiredArgsConstructor
public class DeadlineService {

    private final DeadlineRepository deadlineRepository;
    private final ReminderRepository reminderRepository;

    public List<Deadline> findAll(Long groupId) {
        return groupId == null ? deadlineRepository.findAll() : deadlineRepository.findByGroupId(groupId);
    }

    public Deadline findById(Long id) {
        return deadlineRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deadline " + id + " not found"));
    }

    public Deadline create(Deadline deadline) {
        if (!deadline.getDueAt().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("dueAt must be in the future");
        }
        deadline.setId(null);
        deadline.setStatus(DeadlineStatus.OPEN);
        return deadlineRepository.save(deadline);
    }

    public Deadline update(Long id, Deadline deadline) {
        findById(id);
        deadline.setId(id);
        if (deadline.getStatus() == null) {
            deadline.setStatus(DeadlineStatus.OPEN);
        }
        return deadlineRepository.save(deadline);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        reminderRepository.deleteByDeadlineId(id);
        deadlineRepository.deleteById(id);
    }
}
