package tn.esprit.scheduling.model;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Reminder {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // exactly one of sessionId / deadlineId must be set
    private Long sessionId;
    private Long deadlineId;

    @NotNull
    private Long userId;             // MS2

    @NotNull
    private LocalDateTime remindAt;

    private String channel;          // EMAIL, PUSH...

    private boolean sent;
}
