package studentcardservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import studentcardservice.entity.ProcessedEvent;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}
