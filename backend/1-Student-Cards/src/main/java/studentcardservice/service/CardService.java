package studentcardservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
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

    public CardService(CardRepository cardRepository, CardProgramRepository programRepository) {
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
        copy(request, card);
        return CardResponse.from(cardRepository.save(card));
    }

    public void delete(Long id) {
        cardRepository.delete(getCard(id));
    }

    private Card getCard(Long id) {
        return cardRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found"));
    }

    // Writes the values sent by the client into the entity
    private void copy(CardRequest request, Card card) {
        CardProgram program = programRepository.findById(request.programId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown program"));
        card.setUserId(request.userId());
        card.setCardNumber(request.cardNumber());
        card.setFullName(request.fullName());
        card.setPhotoUrl(request.photoUrl());
        card.setExpiresAt(request.expiresAt());
        card.setProgram(program);
        // no status sent: keep the current one (a new card becomes ACTIVE)
        if (request.status() != null) {
            card.setStatus(request.status());
        }
    }
}