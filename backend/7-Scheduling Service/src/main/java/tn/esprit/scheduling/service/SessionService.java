package tn.esprit.scheduling.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.dto.ProfileDto;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.feignClient.UserClient;
import tn.esprit.scheduling.model.Participant;
import tn.esprit.scheduling.model.Session;
import tn.esprit.scheduling.model.SessionStatus;
import tn.esprit.scheduling.producer.SessionEventProducer;
import tn.esprit.scheduling.repository.ParticipantRepository;
import tn.esprit.scheduling.repository.ReminderRepository;
import tn.esprit.scheduling.repository.RoomRepository;
import tn.esprit.scheduling.repository.SessionRepository;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final SessionRepository sessionRepository;
    private final RoomRepository roomRepository;
    private final ParticipantRepository participantRepository;
    private final ReminderRepository reminderRepository;
    private final UserClient userClient;
    private final SessionEventProducer sessionEventProducer;

    public List<Session> findAll(Long groupId) {
        return groupId == null ? sessionRepository.findAll() : sessionRepository.findByGroupId(groupId);
    }

    public Session findById(Long id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session " + id + " not found"));
    }

    @Transactional
    public Session create(Session session) {
        session.setId(null);
        prepare(session);

        var participantIds = new java.util.LinkedHashSet<Long>();
        if (session.getParticipantIds() != null) {
            participantIds.addAll(session.getParticipantIds());
        }
        var userIds = new java.util.LinkedHashSet<>(participantIds);
        userIds.add(session.getOrganizerId());

        // Synchronous call: MS7 waits for the answer of MS2
        var found = userClient.findByIds(userIds).stream().map(ProfileDto::id).toList();
        if (!found.containsAll(userIds)) {
            throw new ResourceNotFoundException("Some users do not exist: " + userIds);
        }

        Session saved = sessionRepository.save(session);
        for (Long userId : participantIds) {
            Participant p = new Participant();
            p.setSessionId(saved.getId());
            p.setUserId(userId);
            participantRepository.save(p);
        }
        return saved;
    }

    // No @Transactional here: the event must be sent after the save is committed
    public Session update(Long id, Session session) {
        SessionStatus previous = findById(id).getStatus();
        session.setId(id);
        prepare(session);
        Session saved = sessionRepository.save(session);

        if (previous != SessionStatus.DONE && saved.getStatus() == SessionStatus.DONE) {
            sessionEventProducer.sessionCompleted(saved);
        }
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        participantRepository.deleteBySessionId(id);
        reminderRepository.deleteBySessionId(id);
        sessionRepository.deleteById(id);
    }

    // Business rules
    private void prepare(Session s) {
        if (s.getStartAt() == null) {
            if (s.getEndAt() != null) {
                throw new IllegalArgumentException("endAt requires startAt");
            }
            s.setStatus(SessionStatus.TO_SCHEDULE);
        } else {
            if (s.getEndAt() == null || !s.getEndAt().isAfter(s.getStartAt())) {
                throw new IllegalArgumentException("endAt must be after startAt");
            }
            if (s.getStatus() == null || s.getStatus() == SessionStatus.TO_SCHEDULE) {
                s.setStatus(SessionStatus.PLANNED);
            }
        }
        if (s.getRoom() != null) {
            if (s.getRoom().getId() == null) {
                throw new IllegalArgumentException("room.id is required when a room is given");
            }
            Long roomId = s.getRoom().getId();
            s.setRoom(roomRepository.findById(roomId)
                    .orElseThrow(() -> new ResourceNotFoundException("Room " + roomId + " not found")));
        }
    }
}