package studentcardservice.dto;

import studentcardservice.entity.Card;
import studentcardservice.entity.CardStatus;
import studentcardservice.entity.ProgramType;

import java.time.LocalDate;

// What the API returns. authToken is left out on purpose: it is a secret.
public record CardResponse(
        Long id,
        String userId,
        String cardNumber,
        String fullName,
        String photoUrl,
        CardStatus status,
        LocalDate expiresAt,
        String programName,
        ProgramType programType,
        String className,
        String walletPath
) {
    public static CardResponse from(Card card) {
        return new CardResponse(
                card.getId(),
                card.getUserId(),
                card.getCardNumber(),
                card.getFullName(),
                card.getPhotoUrl(),
                card.getStatus(),
                card.getExpiresAt(),
                card.getProgram().getName(),
                card.getProgram().getType(),
                card.getProgram().getClassName(),
                "/api/cards/wallet/" + card.getSerialNumber()
        );
    }
}