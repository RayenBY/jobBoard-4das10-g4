package com.awd.feedback.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;

// Reponse anonyme a un sondage : aucun identifiant d'etudiant n'est stocke
@Entity
public class SurveyResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Survey survey;

    // Note de 1 a 5 sur le fonctionnement du groupe
    private int score;

    @Column(length = 1000)
    private String comment;

    private LocalDateTime submittedAt = LocalDateTime.now();

    public SurveyResponse() {
    }

    public SurveyResponse(Survey survey, int score, String comment) {
        this.survey = survey;
        this.score = score;
        this.comment = comment;
    }

    public Long getId() { return id; }
    public Survey getSurvey() { return survey; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
}