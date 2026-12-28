package tn.esprit.scheduling.model;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Entity
@Table(name = "sessions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Session {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String title;

    @Column(length = 1000)
    private String description;

    // NULL while status = TO_SCHEDULE
    private LocalDateTime startAt;
    private LocalDateTime endAt;

    private String meetingLink;

    @NotNull
    @Enumerated(EnumType.STRING)
    private SessionType type;

    @Enumerated(EnumType.STRING)
    private SessionStatus status;

    @NotNull private Long groupId;      // MS3
    @NotNull private Long courseId;     // MS3
    @NotNull private Long organizerId;  // MS2

    @ManyToOne
    @JoinColumn(name = "room_id")
    private Room room;

    // Sent in the POST body only: not a column, never returned
    @Transient
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    private java.util.List<@NotNull Long> participantIds;
}