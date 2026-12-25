package com.esprit.awd.gamification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "point_transaction")
public class PointTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Logical reference to the student in the User Service (not a foreign key).
    @Column(nullable = false)
    private Long studentId;

    private int points;

    private String reason;

    // Identifiant de l'evenement RabbitMQ d'origine (sert a eviter d'attribuer deux fois les memes points).
    @Column(unique = true)
    private String eventId;

    @Column(nullable = false)
    private Instant createdAt;

    // Equipe (groupId) a laquelle la transaction est rattachee, ou null.
    private Long teamId;

    public PointTransaction() {
    }

    public PointTransaction(Long studentId, int points, String reason, String eventId) {
        this.studentId = studentId;
        this.points = points;
        this.reason = reason;
        // Un eventId vide est traite comme absent (la contrainte d'unicite ne doit pas bloquer les "").
        this.eventId = (eventId == null || eventId.isBlank()) ? null : eventId;
        this.createdAt = Instant.now();
    }

    public PointTransaction(Long studentId, int points, String reason, String eventId, Long teamId) {
        this(studentId, points, reason, eventId);
        this.teamId = teamId;
    }

    public Long getTeamId() { return teamId; }
    public void setTeamId(Long teamId) { this.teamId = teamId; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
