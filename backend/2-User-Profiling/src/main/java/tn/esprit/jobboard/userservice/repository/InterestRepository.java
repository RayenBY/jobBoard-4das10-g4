package tn.esprit.jobboard.userservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.jobboard.userservice.entity.Interest;

@Repository
public interface InterestRepository extends JpaRepository<Interest, Long> {
}
