package tn.university.ms3.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.university.ms3.entity.GroupGenerationRequest;

public interface GroupGenerationRequestRepository extends JpaRepository<GroupGenerationRequest, Long> {

    Optional<GroupGenerationRequest> findByIdAndRequestedBy(Long id, String requestedBy);
}
