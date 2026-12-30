package com.esprit.awd.gamification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Points attribues a une equipe entiere (et non a un etudiant), par exemple apres la cloture d'un sondage
 * de MS6 : les reponses sont anonymes, il n'y a donc pas d'etudiant a recompenser.
 * Le total d'une equipe = points de ses membres + bonus d'equipe.
 */
@Entity
@Table(name = "team_bonus")
public class TeamBonus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long teamId;

    @Column(nullable = false)
    private int points;

    private String reason;

    // Identifiant de l'evenement RabbitMQ d'origine : un meme evenement n'est applique qu'une fois.
    @Column(unique = true)
    private String eventId;

    @Column(nullable = false)
    private Instant createdAt;

    public TeamBonus() {
    }

    public TeamBonus(Long teamId, int points, String reason, String eventId) {
        this.teamId = teamId;
        this.points = points;
        this.reason = reason;
        this.eventId = eventId;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getTeamId() { return teamId; }
    public int getPoints() { return points; }
    public String getReason() { return reason; }
    public String getEventId() { return eventId; }
    public Instant getCreatedAt() { return createdAt; }
}
