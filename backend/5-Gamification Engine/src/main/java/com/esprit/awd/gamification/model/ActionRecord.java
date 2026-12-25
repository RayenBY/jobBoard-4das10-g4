package com.esprit.awd.gamification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Une action realisee par un etudiant (sert a calculer les badges bases sur des actions). */
@Entity
@Table(name = "action_record")
public class ActionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Reference logique vers l'etudiant du User Service (pas de cle etrangere).
    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false)
    private ActionType actionType;

    private Long teamId;

    // Identifiant d'evenement optionnel : un meme eventId n'est enregistre qu'une fois.
    @Column(unique = true)
    private String eventId;

    @Column(nullable = false)
    private Instant createdAt;

    public ActionRecord() {
    }

    public ActionRecord(Long studentId, ActionType actionType, Long teamId, String eventId) {
        this.studentId = studentId;
        this.actionType = actionType;
        this.teamId = teamId;
        this.eventId = (eventId == null || eventId.isBlank()) ? null : eventId;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getStudentId() { return studentId; }
    public ActionType getActionType() { return actionType; }
    public Long getTeamId() { return teamId; }
    public String getEventId() { return eventId; }
    public Instant getCreatedAt() { return createdAt; }
}
