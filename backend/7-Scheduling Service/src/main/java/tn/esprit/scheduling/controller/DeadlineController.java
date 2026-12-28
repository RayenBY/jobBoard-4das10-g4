package tn.esprit.scheduling.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.model.Deadline;
import tn.esprit.scheduling.model.DeadlineStatus;
import tn.esprit.scheduling.repository.DeadlineRepository;
import tn.esprit.scheduling.repository.ReminderRepository;

@RestController
@RequestMapping("/api/scheduling/deadlines")
@RequiredArgsConstructor
public class DeadlineController {

    private final DeadlineRepository deadlineRepository;
    private final ReminderRepository reminderRepository;

    @GetMapping
    public List<Deadline> list(@RequestParam(required = false) Long groupId) {
        return groupId == null ? deadlineRepository.findAll() : deadlineRepository.findByGroupId(groupId);
    }

    @GetMapping("/{id}")
    public Deadline get(@PathVariable Long id) {
        return deadlineRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deadline " + id + " not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Deadline create(@Valid @RequestBody Deadline deadline) {
        deadline.setId(null);
        if (deadline.getStatus() == null) {
            deadline.setStatus(DeadlineStatus.OPEN);
        }
        return deadlineRepository.save(deadline);
    }

    @PutMapping("/{id}")
    public Deadline update(@PathVariable Long id, @Valid @RequestBody Deadline deadline) {
        get(id);
        deadline.setId(id);
        if (deadline.getStatus() == null) {
            deadline.setStatus(DeadlineStatus.OPEN);
        }
        return deadlineRepository.save(deadline);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable Long id) {
        get(id);
        reminderRepository.deleteByDeadlineId(id);
        deadlineRepository.deleteById(id);
    }
}
