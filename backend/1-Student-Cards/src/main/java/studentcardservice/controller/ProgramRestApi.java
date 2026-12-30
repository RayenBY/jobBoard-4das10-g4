package studentcardservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@ApiResponse(responseCode = "401", description = "No token, or an expired one")
public class ProgramRestApi {

    private final ProgramService programService;

    public ProgramRestApi(ProgramService programService) {
        this.programService = programService;
    }

    @Operation(summary = "List all programs")
    @ApiResponse(responseCode = "200", description = "Success", useReturnTypeSchema = true)
    @GetMapping
    public List<CardProgram> findAll() {
        return programService.findAll();
    }

    @Operation(summary = "Get one program by its id")
    @ApiResponse(responseCode = "200", description = "Success", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Program not found")
    @GetMapping("/{id}")
    public CardProgram findById(@PathVariable("id") Long id) {
        return programService.findById(id);
    }

    @Operation(summary = "Create a program")
    @ApiResponse(responseCode = "201", description = "Program created")
    @ApiResponse(responseCode = "400", description = "Invalid fields")
    @ApiResponse(responseCode = "403", description = "Only an admin may do this")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardProgram create(@Valid @RequestBody ProgramRequest request) {
        return programService.create(request);
    }

    @Operation(summary = "Update a program")
    @ApiResponse(responseCode = "200", description = "Success", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid fields")
    @ApiResponse(responseCode = "403", description = "Only an admin may do this")
    @ApiResponse(responseCode = "404", description = "Program not found")
    @PutMapping("/{id}")
    public CardProgram update(@PathVariable("id") Long id, @Valid @RequestBody ProgramRequest request) {
        return programService.update(id, request);
    }

    @Operation(summary = "Delete a program that no card uses")
    @ApiResponse(responseCode = "204", description = "Program deleted")
    @ApiResponse(responseCode = "403", description = "Only an admin may do this")
    @ApiResponse(responseCode = "404", description = "Program not found")
    @ApiResponse(responseCode = "409", description = "A card still uses this program")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        programService.delete(id);
    }
}
