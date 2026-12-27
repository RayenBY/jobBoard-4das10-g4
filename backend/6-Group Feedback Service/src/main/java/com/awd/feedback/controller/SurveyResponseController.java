package com.awd.feedback.controller;

import com.awd.feedback.dto.SurveyResponseRequest;
import com.awd.feedback.dto.SurveyStatsResponse;
import com.awd.feedback.model.SurveyResponse;
import com.awd.feedback.service.SurveyResponseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/feedback/surveys/{surveyId}")
public class SurveyResponseController {

    private final SurveyResponseService service;

    public SurveyResponseController(SurveyResponseService service) {
        this.service = service;
    }

    // CREATE : repondre anonymement
    @PostMapping("/responses")
    @ResponseStatus(HttpStatus.CREATED)
    public SurveyResponse submit(@PathVariable Long surveyId, @Valid @RequestBody SurveyResponseRequest request) {
        return service.submit(surveyId, request);
    }

    // READ : toutes les reponses
    @GetMapping("/responses")
    public List<SurveyResponse> list(@PathVariable Long surveyId) {
        return service.findBySurvey(surveyId);
    }

    // READ : une reponse
    @GetMapping("/responses/{responseId}")
    public SurveyResponse get(@PathVariable Long surveyId, @PathVariable Long responseId) {
        return service.findOne(surveyId, responseId);
    }

    // UPDATE : moderation
    @PutMapping("/responses/{responseId}")
    public SurveyResponse update(@PathVariable Long surveyId, @PathVariable Long responseId,
                                 @Valid @RequestBody SurveyResponseRequest request) {
        return service.update(surveyId, responseId, request);
    }

    // DELETE
    @DeleteMapping("/responses/{responseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long surveyId, @PathVariable Long responseId) {
        service.delete(surveyId, responseId);
    }

    // STATISTIQUES du sondage
    @GetMapping("/stats")
    public SurveyStatsResponse stats(@PathVariable Long surveyId) {
        return service.stats(surveyId);
    }
}