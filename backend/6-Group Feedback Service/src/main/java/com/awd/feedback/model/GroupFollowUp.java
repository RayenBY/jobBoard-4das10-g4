package com.awd.feedback.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

// Suivi d'un groupe par l'enseignant, lie a une equipe de MS5 (groupId = id de l'equipe)
@Entity
public class GroupFollowUp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String groupName;

    // Identifiant de l'equipe dans MS5 Gamification
    private Long groupId;

    // Points de l'equipe recus de MS5 au moment de la creation du suivi
    private int teamPoints;

    @Enumerated(EnumType.STRING)
    private GroupHealth health = GroupHealth.SAIN;

    @Column(length = 1000)
    private String teacherNote;

    private LocalDateTime updatedAt = LocalDateTime.now();

    public GroupFollowUp() {
    }

    public GroupFollowUp(String groupName, GroupHealth health) {
        this.groupName = groupName;
        this.health = health;
    }

    public Long getId() { return id; }
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }
    public int getTeamPoints() { return teamPoints; }
    public void setTeamPoints(int teamPoints) { this.teamPoints = teamPoints; }
    public GroupHealth getHealth() { return health; }
    public void setHealth(GroupHealth health) {
        this.health = health;
        this.updatedAt = LocalDateTime.now();
    }
    public String getTeacherNote() { return teacherNote; }
    public void setTeacherNote(String teacherNote) { this.teacherNote = teacherNote; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}