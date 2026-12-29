package tn.esprit.scheduling.service;

import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.exception.ConflictException;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.model.Availability;
import tn.esprit.scheduling.repository.AvailabilityRepository;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final AvailabilityRepository availabilityRepository;

    public List<Availability> findAll(Long userId) {
        return userId == null ? availabilityRepository.findAll() : availabilityRepository.findByUserId(userId);
    }

    public Availability findById(Long id) {
        return availabilityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Availability " + id + " not found"));
    }

    public Availability create(Availability a) {
        a.setId(null);
        check(a, -1L);
        return availabilityRepository.save(a);
    }

    public Availability update(Long id, Availability a) {
        findById(id);
        a.setId(id);
        check(a, id);
        return availabilityRepository.save(a);
    }

    public void delete(Long id) {
        findById(id);
        availabilityRepository.deleteById(id);
    }

    private void check(Availability a, Long excludedId) {
        if (!a.getStartTime().isBefore(a.getEndTime())) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
        if (availabilityRepository.existsByUserIdAndDayOfWeekAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                a.getUserId(), a.getDayOfWeek(), a.getEndTime(), a.getStartTime(), excludedId)) {
            throw new ConflictException("This slot overlaps another availability of the user");
        }
    }
}
