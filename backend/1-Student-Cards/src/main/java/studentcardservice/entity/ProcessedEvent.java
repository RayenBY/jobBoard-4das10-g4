package studentcardservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "processed_event")
public class ProcessedEvent {

    // The id written in the RabbitMQ message (a UUID). We do not generate it.
    // Being the primary key, the database refuses a second row with the same id.
    @Id
    @Column(length = 36)
    private String eventId;

    // Kind of message, for example PROFILE_UPDATED
    @Column(nullable = false, length = 100)
    private String eventType;

    // Filled automatically when the row is first saved
    @Column(nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private LocalDateTime processedAt;

    @PrePersist
    void onCreate() {
        processedAt = LocalDateTime.now();
    }
}