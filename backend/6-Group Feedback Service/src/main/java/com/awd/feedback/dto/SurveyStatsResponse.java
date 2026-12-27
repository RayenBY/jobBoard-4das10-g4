package com.awd.feedback.dto;

public record SurveyStatsResponse(Long surveyId, long responseCount, double averageScore) {
}