package com.esprit.awd.gamification.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Equipe (groupe de projet). L'identifiant est le groupId fourni par le reste de la plateforme. */
@Entity
@Table(name = "team")
public class Team {

    @Id
    private Long id;

    private String name;

    private String emblem;

    public Team() {
    }

    public Team(Long id, String name, String emblem) {
        this.id = id;
        this.name = name;
        this.emblem = emblem;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmblem() { return emblem; }
    public void setEmblem(String emblem) { this.emblem = emblem; }
}
