package tn.esprit.scheduling.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.model.Availability;
import tn.esprit.scheduling.repository.AvailabilityRepository;

@RestController
@RequestMapping("/api/scheduling/availabilities")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityRepository availabilityRepository;

    @GetMapping
    public List<Availability> list(@RequestParam(required = false) Long userId) {
        return userId == null ? availabilityRepository.findAll() : availabilityRepository.findByUserId(userId);
    }

    @GetMapping("/{id}")
    public Availability get(@PathVariable Long id) {
        return availabilityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Availability " + id + " not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Availability create(@Valid @RequestBody Availability a) {
        a.setId(null);
        check(a);
        return availabilityRepository.save(a);
    }

    @PutMapping("/{id}")
    public Availability update(@PathVariable Long id, @Valid @RequestBody Availability a) {
        get(id);
        a.setId(id);
        check(a);
        return availabilityRepository.save(a);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        get(id);
        availabilityRepository.deleteById(id);
    }

    private void check(Availability a) {
        if (!a.getStartTime().isBefore(a.getEndTime())) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
    }
}
