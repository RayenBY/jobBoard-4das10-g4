package com.awd.feedback.service;

import com.awd.feedback.dto.SurveyResponseRequest;
import com.awd.feedback.dto.SurveyStatsResponse;
import com.awd.feedback.model.Survey;
import com.awd.feedback.model.SurveyResponse;
import com.awd.feedback.repository.SurveyResponseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SurveyResponseService {

    private final SurveyResponseRepository responseRepository;
    private final SurveyService surveyService;

    public SurveyResponseService(SurveyResponseRepository responseRepository, SurveyService surveyService) {
        this.responseRepository = responseRepository;
        this.surveyService = surveyService;
    }

    // Lecture : toutes les reponses d'un sondage (404 si le sondage n'existe pas)
    public List<SurveyResponse> findBySurvey(Long surveyId) {
        surveyService.findById(surveyId);
        return responseRepository.findBySurveyId(surveyId);
    }

    // Lecture : une reponse, uniquement si elle appartient a ce sondage
    public SurveyResponse findOne(Long surveyId, Long responseId) {
        SurveyResponse response = responseRepository.findById(responseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reponse introuvable : " + responseId));
        if (response.getSurvey() == null || !response.getSurvey().getId().equals(surveyId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reponse " + responseId + " absente du sondage " + surveyId);
        }
        return response;
    }

    // Creation anonyme : refusee si le sondage est clos
    public SurveyResponse submit(Long surveyId, SurveyResponseRequest request) {
        Survey survey = surveyService.findById(surveyId);
        if (!survey.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Sondage clos : " + surveyId);
        }
        return responseRepository.save(new SurveyResponse(survey, request.score(), request.comment()));
    }

    // Modification : moderation par l'enseignant (le score et le commentaire seulement)
    public SurveyResponse update(Long surveyId, Long responseId, SurveyResponseRequest request) {
        SurveyResponse response = findOne(surveyId, responseId);
        response.setScore(request.score());
        response.setComment(request.comment());
        return responseRepository.save(response);
    }

    public void delete(Long surveyId, Long responseId) {
        responseRepository.delete(findOne(surveyId, responseId));
    }

    // Statistiques du sondage : nombre de reponses et moyenne des scores
    public SurveyStatsResponse stats(Long surveyId) {
        List<SurveyResponse> responses = findBySurvey(surveyId);
        double average = responses.stream().mapToInt(SurveyResponse::getScore).average().orElse(0.0);
        return new SurveyStatsResponse(surveyId, responses.size(), average);
    }
}