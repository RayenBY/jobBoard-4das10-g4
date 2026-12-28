package com.awd.feedback.repository;

import com.awd.feedback.model.Survey;
import org.springframework.data.jpa.repository.JpaRepository;

// Acces a la base des sondages : save, findAll, findById, delete sont fournis par Spring Data
public interface SurveyRepository extends JpaRepository<Survey, Long> {

    boolean existsByEventId(String eventId);
}