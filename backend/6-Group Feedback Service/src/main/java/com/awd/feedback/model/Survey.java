package com.awd.feedback.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

// Sondage anonyme sur le fonctionnement d'un groupe pendant le projet
@Entity
public class Survey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String groupName;
    private boolean active = true;
    private LocalDateTime createdAt = LocalDateTime.now();

    // Rempli seulement pour un sondage cree par session.completed
    @Column(unique = true)
    private String eventId;

    public Survey() {
    }

    public Survey(String title, String groupName) {
        this.title = title;
        this.groupName = groupName;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
}