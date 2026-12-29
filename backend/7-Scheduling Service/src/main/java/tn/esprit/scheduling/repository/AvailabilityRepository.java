package tn.esprit.scheduling.repository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.scheduling.model.Availability;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {
    List<Availability> findByUserId(Long userId);

    boolean existsByUserIdAndDayOfWeekAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
            Long userId, DayOfWeek dayOfWeek, LocalTime endTime, LocalTime startTime, Long id);
}
