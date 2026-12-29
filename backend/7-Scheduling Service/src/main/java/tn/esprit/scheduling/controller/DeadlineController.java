package tn.esprit.scheduling.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.model.Deadline;
import tn.esprit.scheduling.service.DeadlineService;

@Tag(name = "Deadlines")
@RestController
@RequestMapping("/api/scheduling/deadlines")
@RequiredArgsConstructor
public class DeadlineController {

    private final DeadlineService deadlineService;

    @GetMapping
    public List<Deadline> list(@RequestParam(required = false) Long groupId) {
        return deadlineService.findAll(groupId);
    }

    @GetMapping("/{id}")
    public Deadline get(@PathVariable Long id) {
        return deadlineService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Deadline create(@Valid @RequestBody Deadline deadline) {
        return deadlineService.create(deadline);
    }

    @PutMapping("/{id}")
    public Deadline update(@PathVariable Long id, @Valid @RequestBody Deadline deadline) {
        return deadlineService.update(id, deadline);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        deadlineService.delete(id);
    }
}
