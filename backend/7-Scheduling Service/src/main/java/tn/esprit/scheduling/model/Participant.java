package tn.esprit.scheduling.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Entity
@Table(name = "participants",
       uniqueConstraints = @UniqueConstraint(columnNames = {"sessionId", "userId"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Participant {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long sessionId;          // set from the URL

    @NotNull
    private Long userId;             // MS2

    @Enumerated(EnumType.STRING)
    private ParticipationResponse response = ParticipationResponse.PENDING;

    private boolean attended;
}
