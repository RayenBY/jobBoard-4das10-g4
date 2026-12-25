package tn.esprit.jobboard.userservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.jobboard.userservice.dto.InterestResponse;
import tn.esprit.jobboard.userservice.service.InterestService;

import java.util.List;

@RestController
@RequestMapping("/api/interests")
@Tag(name = "Interests", description = "Catalogue of interests")
public class InterestController {

    private final InterestService interestService;

    public InterestController(InterestService interestService) {
        this.interestService = interestService;
    }

    @GetMapping
    @Operation(summary = "List the interests of the catalogue")
    @ApiResponse(responseCode = "200", description = "List of interests")
    public List<InterestResponse> findAll() {
        return interestService.findAll();
    }
}
