package studentcardservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import studentcardservice.entity.CardStatus;

import java.time.LocalDate;

// What the client sends to create or update a card
public record CardRequest(
        @NotBlank @Size(max = 64) String userId,
        @NotBlank @Size(max = 32) String cardNumber,
        @NotBlank String fullName,
        @Size(max = 500) String photoUrl,
        CardStatus status,
        LocalDate expiresAt,
        @NotNull Long programId
) {
}