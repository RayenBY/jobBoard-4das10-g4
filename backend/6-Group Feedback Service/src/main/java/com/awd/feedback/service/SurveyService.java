package com.awd.feedback.service;

import com.awd.feedback.event.SurveyCompletedEvent;
import com.awd.feedback.model.Survey;
import com.awd.feedback.model.SurveyResponse;
import com.awd.feedback.producer.SurveyEventProducer;
import com.awd.feedback.repository.SurveyRepository;
import com.awd.feedback.repository.SurveyResponseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class SurveyService {

    private final SurveyRepository surveyRepository;
    private final SurveyResponseRepository responseRepository;
    private final SurveyEventProducer producer;

    public SurveyService(SurveyRepository surveyRepository,
                         SurveyResponseRepository responseRepository,
                         SurveyEventProducer producer) {
        this.surveyRepository = surveyRepository;
        this.responseRepository = responseRepository;
        this.producer = producer;
    }

    public List<Survey> findAll() {
        return surveyRepository.findAll();
    }

    public Survey findById(Long id) {
        return surveyRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sondage introuvable : " + id));
    }

    public Survey create(Survey survey) {
        return surveyRepository.save(survey);
    }

    public Survey update(Long id, Survey data) {
        Survey survey = findById(id);
        boolean wasActive = survey.isActive();

        survey.setTitle(data.getTitle());
        survey.setGroupName(data.getGroupName());
        survey.setActive(data.isActive());
        Survey saved = surveyRepository.save(survey);

        // Passage de actif a clos : on publie le resultat du groupe
        if (wasActive && !saved.isActive()) {
            publishCompleted(saved);
        }
        return saved;
    }

    public void delete(Long id) {
        surveyRepository.delete(findById(id));
    }

    private void publishCompleted(Survey survey) {
        List<SurveyResponse> responses = responseRepository.findBySurveyId(survey.getId());
        double average = responses.stream().mapToInt(SurveyResponse::getScore).average().orElse(0.0);
        producer.publishSurveyCompleted(new SurveyCompletedEvent(
                UUID.randomUUID().toString(),
                survey.getId(),
                survey.getGroupName(),
                responses.size(),
                average));
    }
}