package tn.esprit.scheduling.service;

import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.dto.ParticipantUpdate;
import tn.esprit.scheduling.exception.ConflictException;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.model.*;
import tn.esprit.scheduling.producer.AttendanceEventProducer;
import tn.esprit.scheduling.repository.ParticipantRepository;
import tn.esprit.scheduling.repository.SessionRepository;

@Service
@RequiredArgsConstructor
public class ParticipantService {

    private final ParticipantRepository participantRepository;
    private final SessionRepository sessionRepository;
    private final AttendanceEventProducer attendanceEventProducer;

    public List<Participant> findBySession(Long sessionId) {
        findSession(sessionId);
        return participantRepository.findBySessionId(sessionId);
    }

    public Participant findById(Long id) {
        return participantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Participant " + id + " not found"));
    }

    public Participant invite(Long sessionId, Participant p) {
        Session session = findSession(sessionId);
        if (session.getStatus() == SessionStatus.DONE || session.getStatus() == SessionStatus.CANCELLED) {
            throw new ConflictException("Cannot invite to a " + session.getStatus() + " session");
        }
        if (participantRepository.existsBySessionIdAndUserId(sessionId, p.getUserId())) {
            throw new ConflictException("User " + p.getUserId() + " is already invited to session " + sessionId);
        }
        if (session.getRoom() != null
                && participantRepository.countBySessionId(sessionId) >= session.getRoom().getCapacity()) {
            throw new ConflictException("The room is full");
        }
        p.setId(null);
        p.setSessionId(sessionId);
        p.setAttended(false); // attendance is recorded only through PUT
        if (p.getResponse() == null) {
            p.setResponse(ParticipationResponse.PENDING);
        }
        return participantRepository.save(p);
    }

    public Participant update(Long id, ParticipantUpdate body) {
        Participant p = findById(id);
        boolean wasAttended = p.isAttended();
        if (body.response() != null) {
            p.setResponse(body.response());
        }
        if (body.attended() != null) {
            SessionStatus status = findSession(p.getSessionId()).getStatus();
            if (status != SessionStatus.PLANNED && status != SessionStatus.DONE) {
                throw new ConflictException("Attendance cannot be recorded on a " + status + " session");
            }
            p.setAttended(body.attended());
        }
        Participant saved = participantRepository.save(p);

        // Publish only when attendance goes from false to true, after the save
        if (!wasAttended && saved.isAttended()) {
            attendanceEventProducer.attendanceRecorded(saved.getSessionId(), saved.getUserId());
        }
        return saved;
    }

    public void delete(Long id) {
        findById(id);
        participantRepository.deleteById(id);
    }

    private Session findSession(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session " + sessionId + " not found"));
    }
}
