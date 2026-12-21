package com.awd.feedback.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

// Suivi d'un groupe par l'enseignant, mis a jour selon son etat de sante
@Entity
public class GroupFollowUp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String groupName;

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
    public GroupHealth getHealth() { return health; }
    public void setHealth(GroupHealth health) {
        this.health = health;
        this.updatedAt = LocalDateTime.now();
    }
    public String getTeacherNote() { return teacherNote; }
    public void setTeacherNote(String teacherNote) { this.teacherNote = teacherNote; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}