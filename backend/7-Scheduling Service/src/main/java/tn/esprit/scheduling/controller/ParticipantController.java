package tn.esprit.scheduling.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.exception.ConflictException;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.model.Participant;
import tn.esprit.scheduling.model.ParticipationResponse;
import tn.esprit.scheduling.producer.AttendanceEventProducer;
import tn.esprit.scheduling.repository.ParticipantRepository;
import tn.esprit.scheduling.repository.SessionRepository;

@RestController
@RequestMapping("/api/scheduling")
@RequiredArgsConstructor
public class ParticipantController {

    private final ParticipantRepository participantRepository;
    private final SessionRepository sessionRepository;
    private final AttendanceEventProducer attendanceEventProducer;

    @GetMapping("/sessions/{sessionId}/participants")
    public List<Participant> list(@PathVariable Long sessionId) {
        checkSession(sessionId);
        return participantRepository.findBySessionId(sessionId);
    }

    @PostMapping("/sessions/{sessionId}/participants")
    @ResponseStatus(HttpStatus.CREATED)
    public Participant invite(@PathVariable Long sessionId, @Valid @RequestBody Participant p) {
        checkSession(sessionId);
        if (participantRepository.existsBySessionIdAndUserId(sessionId, p.getUserId())) {
            throw new ConflictException("User " + p.getUserId() + " is already invited to session " + sessionId);
        }
        p.setId(null);
        p.setSessionId(sessionId);
        p.setAttended(false); // attendance is recorded only through PUT
        if (p.getResponse() == null) {
            p.setResponse(ParticipationResponse.PENDING);
        }
        return participantRepository.save(p);
    }

    @GetMapping("/participants/{id}")
    public Participant get(@PathVariable Long id) {
        return participantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Participant " + id + " not found"));
    }

    // Only the response and attendance can change
    @PutMapping("/participants/{id}")
    public Participant update(@PathVariable Long id, @RequestBody Participant body) {
        Participant p = get(id);
        if (body.getResponse() != null) {
            p.setResponse(body.getResponse());
        }
        boolean wasAttended = p.isAttended();
        p.setAttended(body.isAttended());
        Participant saved = participantRepository.save(p);

        // Publish only when attendance goes from false to true, after the save
        if (!wasAttended && saved.isAttended()) {
            attendanceEventProducer.attendanceRecorded(saved.getSessionId(), saved.getUserId());
        }
        return saved;
    }

    @DeleteMapping("/participants/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        get(id);
        participantRepository.deleteById(id);
    }

    private void checkSession(Long sessionId) {
        if (!sessionRepository.existsById(sessionId)) {
            throw new ResourceNotFoundException("Session " + sessionId + " not found");
        }
    }
}