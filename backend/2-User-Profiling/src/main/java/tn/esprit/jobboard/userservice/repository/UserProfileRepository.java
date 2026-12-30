package tn.esprit.jobboard.userservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.jobboard.userservice.entity.UserProfile;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    boolean existsByAccountId(UUID accountId);

    Optional<UserProfile> findByAccountId(UUID accountId);

    /** True if at least one profile has this skill. */
    boolean existsBySkillsSkillId(Long skillId);
}
