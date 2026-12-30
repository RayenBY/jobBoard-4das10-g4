package studentcardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import studentcardservice.dto.CardRequest;
import studentcardservice.dto.CardResponse;
import studentcardservice.service.CardService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;

@RestController
@RequestMapping("/api/cards")
@Tag(name = "Student Cards", description = "Student and teacher cards, QR code and Apple Wallet")
public class CardRestApi {

    private final CardService cardService;

    public CardRestApi(CardService cardService) {
        this.cardService = cardService;
    }

    @Operation(summary = "List all cards")
    @GetMapping
    public List<CardResponse> findAll() {
        return cardService.findAll();
    }

    @Operation(summary = "Get one card by its id")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @cardAccess.isOwner(#id, authentication.name)")
    public CardResponse findById(@PathVariable("id") Long id) {
        return cardService.findById(id);
    }
    @Operation(summary = "Search cards by name, page by page")
    @GetMapping("/search")
    public PagedModel<CardResponse> search(
            @RequestParam(name = "name", defaultValue = "") String name,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size) {
        return new PagedModel<>(cardService.search(name, page, size));
    }

    @Operation(summary = "Create a card")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardResponse create(@Valid @RequestBody CardRequest request) {
        return cardService.create(request);
    }

    @Operation(summary = "Update a card")
    @PutMapping("/{id}")
    public CardResponse update(@PathVariable("id") Long id, @Valid @RequestBody CardRequest request) {
        return cardService.update(id, request);
    }

    @Operation(summary = "Delete a card")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        cardService.delete(id);
    }
}