package studentcardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
@ApiResponse(responseCode = "401", description = "No token, or an expired one")
public class CardRestApi {

    private final CardService cardService;

    public CardRestApi(CardService cardService) {
        this.cardService = cardService;
    }

    @Operation(summary = "List all cards")
    @ApiResponse(responseCode = "200", description = "Success", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", description = "Only an admin may do this")
    @GetMapping
    public List<CardResponse> findAll() {
        return cardService.findAll();
    }

    @Operation(summary = "Get one card by its id")
    @ApiResponse(responseCode = "200", description = "Success", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", description = "Not an admin and not the owner")
    @ApiResponse(responseCode = "404", description = "Card not found")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @cardAccess.isOwner(#id, authentication.name)")
    public CardResponse findById(@PathVariable("id") Long id) {
        return cardService.findById(id);
    }
    @Operation(summary = "Search cards by name, page by page")
    @ApiResponse(responseCode = "200", description = "Success", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid page or size")
    @ApiResponse(responseCode = "403", description = "Only an admin may do this")
    @GetMapping("/search")
    public PagedModel<CardResponse> search(
            @RequestParam(name = "name", defaultValue = "") String name,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size) {
        return new PagedModel<>(cardService.search(name, page, size));
    }

    @Operation(summary = "Create a card")
    @ApiResponse(responseCode = "201", description = "Card created")
    @ApiResponse(responseCode = "400", description = "Invalid fields or unknown program")
    @ApiResponse(responseCode = "403", description = "Only an admin may do this")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "409", description = "This person already has a card, or the number is used")
    @ApiResponse(responseCode = "502", description = "Unreadable answer from User Profiling")
    @ApiResponse(responseCode = "503", description = "User Profiling is unavailable")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardResponse create(@Valid @RequestBody CardRequest request) {
        return cardService.create(request);
    }

    @Operation(summary = "Update a card")
    @ApiResponse(responseCode = "200", description = "Success", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid fields or unknown program")
    @ApiResponse(responseCode = "403", description = "Only an admin may do this")
    @ApiResponse(responseCode = "404", description = "Card or user not found")
    @ApiResponse(responseCode = "409", description = "This person already has a card, or the number is used")
    @ApiResponse(responseCode = "502", description = "Unreadable answer from User Profiling")
    @ApiResponse(responseCode = "503", description = "User Profiling is unavailable")
    @PutMapping("/{id}")
    public CardResponse update(@PathVariable("id") Long id, @Valid @RequestBody CardRequest request) {
        return cardService.update(id, request);
    }

    @Operation(summary = "Delete a card")
    @ApiResponse(responseCode = "204", description = "Card deleted")
    @ApiResponse(responseCode = "403", description = "Only an admin may do this")
    @ApiResponse(responseCode = "404", description = "Card not found")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        cardService.delete(id);
    }
}