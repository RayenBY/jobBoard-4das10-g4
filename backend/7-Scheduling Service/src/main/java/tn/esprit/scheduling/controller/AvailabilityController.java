package tn.esprit.scheduling.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.model.Availability;
import tn.esprit.scheduling.service.AvailabilityService;

@Tag(name = "Availabilitys")
@RestController
@RequestMapping("/api/scheduling/availabilities")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    @GetMapping
    public List<Availability> list(@RequestParam(required = false) Long userId) {
        return availabilityService.findAll(userId);
    }

    @GetMapping("/{id}")
    public Availability get(@PathVariable Long id) {
        return availabilityService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Availability create(@Valid @RequestBody Availability availability) {
        return availabilityService.create(availability);
    }

    @PutMapping("/{id}")
    public Availability update(@PathVariable Long id, @Valid @RequestBody Availability availability) {
        return availabilityService.update(id, availability);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        availabilityService.delete(id);
    }
}
