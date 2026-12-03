package studentcardservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(
        name = "pass_registration",
        uniqueConstraints = @UniqueConstraint(columnNames = {"device_library_id", "card_id"})
)
public class PassRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    // Many registrations (one per iPhone) belong to one card
    @ManyToOne(optional = false)
    @JoinColumn(name = "card_id", nullable = false)
    private Card card;

    // Identifier of the Wallet app on that iPhone (given by Apple)
    @Column(name = "device_library_id", nullable = false, length = 100)
    private String deviceLibraryId;

    // Address Apple needs to send a notification to that iPhone (given by Apple)
    @Column(nullable = false, length = 255)
    private String pushToken;

    // Filled automatically when the row is first saved
    @Column(nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private LocalDateTime registeredAt;

    @PrePersist
    void onCreate() {
        registeredAt = LocalDateTime.now();
    }
}