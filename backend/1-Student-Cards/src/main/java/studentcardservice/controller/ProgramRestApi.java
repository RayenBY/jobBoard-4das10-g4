package studentcardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import studentcardservice.dto.ProgramRequest;
import studentcardservice.entity.CardProgram;
import studentcardservice.service.ProgramService;

import java.util.List;

// Under /api/cards so the gateway route already covers it
@RestController
@RequestMapping("/api/cards/programs")
@Tag(name = "Card Programs", description = "Class and colors shared by cards")
public class ProgramRestApi {

    private final ProgramService programService;

    public ProgramRestApi(ProgramService programService) {
        this.programService = programService;
    }

    @Operation(summary = "List all programs")
    @GetMapping
    public List<CardProgram> findAll() {
        return programService.findAll();
    }

    @Operation(summary = "Create a program")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardProgram create(@Valid @RequestBody ProgramRequest request) {
        return programService.create(request);
    }

    @Operation(summary = "Update a program")
    @PutMapping("/{id}")
    public CardProgram update(@PathVariable("id") Long id, @Valid @RequestBody ProgramRequest request) {
        return programService.update(id, request);
    }
}
