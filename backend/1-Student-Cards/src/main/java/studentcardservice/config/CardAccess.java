package studentcardservice.config;

import feign.FeignException;
import org.springframework.stereotype.Component;
import studentcardservice.client.UserClient;
import studentcardservice.repository.CardRepository;

// Is this card the card of the logged-in person?
@Component("cardAccess")
public class CardAccess {

    private final CardRepository cardRepository;
    private final UserClient userClient;

    public CardAccess(CardRepository cardRepository, UserClient userClient) {
        this.cardRepository = cardRepository;
        this.userClient = userClient;
    }

    // accountId = the Keycloak user id written in the token
    public boolean isOwner(Long cardId, String accountId) {
        return cardRepository.findById(cardId).map(card -> {
            try {
                return accountId.equals(userClient.findById(card.getUserId()).accountId());
            } catch (FeignException e) {
                return false; // cannot check, so refuse
            }
        }).orElse(false);
    }
}
