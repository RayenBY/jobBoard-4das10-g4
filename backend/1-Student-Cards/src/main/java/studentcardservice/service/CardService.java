package studentcardservice.service;

import feign.FeignException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import studentcardservice.client.UserClient;
import studentcardservice.client.UserProfile;
import studentcardservice.dto.CardRequest;
import studentcardservice.dto.CardResponse;
import studentcardservice.entity.Card;
import studentcardservice.entity.CardProgram;
import studentcardservice.repository.CardProgramRepository;
import studentcardservice.repository.CardRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.List;

@Service
public class CardService {

    private final CardRepository cardRepository;
    private final CardProgramRepository programRepository;

    private final UserClient userClient;

    public CardService(CardRepository cardRepository, CardProgramRepository programRepository,
                       UserClient userClient) {
        this.userClient = userClient;
        this.cardRepository = cardRepository;
        this.programRepository = programRepository;
    }

    public List<CardResponse> findAll() {
        return cardRepository.findAll().stream()
                .map(CardResponse::from)
                .toList();
    }

    public CardResponse findById(Long id) {
        return CardResponse.from(getCard(id));
    }
    public Page<CardResponse> search(String name, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("fullName"));
        return cardRepository.findByFullNameContainingIgnoreCase(name, pageRequest)
                .map(CardResponse::from);
    }
    public CardResponse create(CardRequest request) {
        if (cardRepository.existsByUserId(request.userId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This person already has a card");
        }
        if (cardRepository.existsByCardNumber(request.cardNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This card number is already used");
        }
        Card card = new Card();
        copy(request, card);
        copyProfile(fetchUser(request.userId()), card);
        return CardResponse.from(cardRepository.save(card));
    }

    public CardResponse update(Long id, CardRequest request) {
        Card card = getCard(id);
        if (cardRepository.existsByUserIdAndIdNot(request.userId(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This person already has a card");
        }
        if (cardRepository.existsByCardNumberAndIdNot(request.cardNumber(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This card number is already used");
        }
        // ask User Profiling only if the card moves to another person
        UserProfile newOwner = card.getUserId().equals(request.userId()) ? null : fetchUser(request.userId());
        copy(request, card);
        if (newOwner != null) {
            copyProfile(newOwner, card);
        }
        return CardResponse.from(cardRepository.save(card));
    }

    public void delete(Long id) {
        cardRepository.delete(getCard(id));
    }

    private Card getCard(Long id) {
        return cardRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found"));
    }

    // Synchronous call to User Profiling, with each failure turned into a clear HTTP status
    private UserProfile fetchUser(String userId) {
        UserProfile user;
        try {
            user = userClient.findById(userId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        } catch (FeignException.BadRequest e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId must be a profile id (a number)");
        } catch (DecodeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unreadable answer from User Profiling");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "User Profiling is unavailable");
        }
        if (user == null || user.firstName() == null || user.lastName() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User Profiling sent no name");
        }
        return user;
    }

    private void copyProfile(UserProfile user, Card card) {
        card.setFullName(user.firstName() + " " + user.lastName());
        card.setPhotoUrl(user.avatarUrl());
    }

    // Writes the values sent by the client into the entity
    private void copy(CardRequest request, Card card) {
        CardProgram program = programRepository.findById(request.programId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown program"));
        card.setUserId(request.userId());
        card.setCardNumber(request.cardNumber());
        card.setExpiresAt(request.expiresAt());
        card.setProgram(program);
        // no status sent: keep the current one (a new card becomes ACTIVE)
        if (request.status() != null) {
            card.setStatus(request.status());
        }
    }
}