package tn.esprit.scheduling.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.dto.ParticipantUpdate;
import tn.esprit.scheduling.model.Participant;
import tn.esprit.scheduling.service.ParticipantService;

@Tag(name = "Participants")
@RestController
@RequestMapping("/api/scheduling")
@RequiredArgsConstructor
public class ParticipantController {

    private final ParticipantService participantService;

    @GetMapping("/sessions/{sessionId}/participants")
    public List<Participant> list(@PathVariable Long sessionId) {
        return participantService.findBySession(sessionId);
    }

    @PostMapping("/sessions/{sessionId}/participants")
    @ResponseStatus(HttpStatus.CREATED)
    public Participant invite(@PathVariable Long sessionId, @Valid @RequestBody Participant p) {
        return participantService.invite(sessionId, p);
    }

    @GetMapping("/participants/{id}")
    public Participant get(@PathVariable Long id) {
        return participantService.findById(id);
    }

    // A student can answer an invitation; only a tutor or admin records attendance
    @PutMapping("/participants/{id}")
    public Participant update(@PathVariable Long id, @RequestBody ParticipantUpdate body,
                              HttpServletRequest request) {
        if (body.attended() != null && !request.isUserInRole("TUTOR") && !request.isUserInRole("ADMIN")) {
            throw new AccessDeniedException("Only a tutor or an admin can record attendance");
        }
        return participantService.update(id, body);
    }

    @DeleteMapping("/participants/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        participantService.delete(id);
    }
}
