package tn.esprit.scheduling.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.model.Reminder;
import tn.esprit.scheduling.repository.DeadlineRepository;
import tn.esprit.scheduling.repository.ReminderRepository;
import tn.esprit.scheduling.repository.SessionRepository;

@RestController
@RequestMapping("/api/scheduling/reminders")
@RequiredArgsConstructor
public class ReminderController {

    private final ReminderRepository reminderRepository;
    private final SessionRepository sessionRepository;
    private final DeadlineRepository deadlineRepository;

    @GetMapping
    public List<Reminder> list(@RequestParam(required = false) Long userId) {
        return userId == null ? reminderRepository.findAll() : reminderRepository.findByUserId(userId);
    }

    @GetMapping("/{id}")
    public Reminder get(@PathVariable Long id) {
        return reminderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder " + id + " not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reminder create(@Valid @RequestBody Reminder reminder) {
        reminder.setId(null);
        check(reminder);
        return reminderRepository.save(reminder);
    }

    @PutMapping("/{id}")
    public Reminder update(@PathVariable Long id, @Valid @RequestBody Reminder reminder) {
        get(id);
        reminder.setId(id);
        check(reminder);
        return reminderRepository.save(reminder);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        get(id);
        reminderRepository.deleteById(id);
    }

    // A reminder belongs to a Session OR a Deadline (not both, not none)
    private void check(Reminder r) {
        boolean hasSession = r.getSessionId() != null;
        boolean hasDeadline = r.getDeadlineId() != null;
        if (hasSession == hasDeadline) {
            throw new IllegalArgumentException("Give exactly one of sessionId or deadlineId");
        }
        if (hasSession && !sessionRepository.existsById(r.getSessionId())) {
            throw new ResourceNotFoundException("Session " + r.getSessionId() + " not found");
        }
        if (hasDeadline && !deadlineRepository.existsById(r.getDeadlineId())) {
            throw new ResourceNotFoundException("Deadline " + r.getDeadlineId() + " not found");
        }
    }
}
