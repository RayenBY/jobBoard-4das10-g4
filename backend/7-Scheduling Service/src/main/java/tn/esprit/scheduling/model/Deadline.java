package tn.esprit.scheduling.model;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Deadline {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String title;

    @NotNull
    private LocalDateTime dueAt;

    @NotNull private Long groupId;   // MS3
    @NotNull private Long courseId;  // MS3

    @Enumerated(EnumType.STRING)
    private DeadlineStatus status = DeadlineStatus.OPEN;
}
