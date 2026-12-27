package com.awd.feedback.repository;

import com.awd.feedback.model.GroupFollowUp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GroupFollowUpRepository extends JpaRepository<GroupFollowUp, Long> {

    Optional<GroupFollowUp> findByGroupName(String groupName);
}