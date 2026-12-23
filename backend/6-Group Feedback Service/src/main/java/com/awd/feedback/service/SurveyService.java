package com.awd.feedback.service;

import com.awd.feedback.model.Survey;
import com.awd.feedback.repository.SurveyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SurveyService {

    private final SurveyRepository surveyRepository;

    public SurveyService(SurveyRepository surveyRepository) {
        this.surveyRepository = surveyRepository;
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
        survey.setTitle(data.getTitle());
        survey.setGroupName(data.getGroupName());
        survey.setActive(data.isActive());
        return surveyRepository.save(survey);
    }

    public void delete(Long id) {
        surveyRepository.delete(findById(id));
    }
}