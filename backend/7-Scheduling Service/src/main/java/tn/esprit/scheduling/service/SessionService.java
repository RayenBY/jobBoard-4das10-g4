package tn.esprit.scheduling.service;

import java.util.LinkedHashSet;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.dto.ProfileDto;
import tn.esprit.scheduling.exception.ConflictException;
import tn.esprit.scheduling.exception.ResourceNotFoundException;
import tn.esprit.scheduling.feignClient.UserClient;
import tn.esprit.scheduling.model.*;
import tn.esprit.scheduling.producer.SessionEventProducer;
import tn.esprit.scheduling.repository.*;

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
        if (session.getStatus() == SessionStatus.DONE || session.getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalArgumentException("A new session cannot be DONE or CANCELLED");
        }

        var participantIds = new LinkedHashSet<Long>();
        if (session.getParticipantIds() != null) {
            participantIds.addAll(session.getParticipantIds());
        }
        prepare(session, -1L, participantIds.size()); // -1: no session to exclude

        var userIds = new LinkedHashSet<>(participantIds);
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
        if (previous == SessionStatus.DONE || previous == SessionStatus.CANCELLED) {
            throw new ConflictException("A " + previous + " session cannot be modified");
        }
        session.setId(id);
        prepare(session, id, participantRepository.countBySessionId(id));
        Session saved = sessionRepository.save(session);

        if (saved.getStatus() == SessionStatus.DONE) {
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
    private void prepare(Session s, Long excludedId, long participantCount) {
        if (s.getStartAt() == null) {
            if (s.getEndAt() != null) {
                throw new IllegalArgumentException("endAt requires startAt");
            }
            if (s.getStatus() == SessionStatus.DONE) {
                throw new IllegalArgumentException("A session without a date cannot be DONE");
            }
            if (s.getStatus() != SessionStatus.CANCELLED) {
                s.setStatus(SessionStatus.TO_SCHEDULE);
            }
        } else {
            if (s.getEndAt() == null || !s.getEndAt().isAfter(s.getStartAt())) {
                throw new IllegalArgumentException("endAt must be after startAt");
            }
            if (s.getStatus() == null || s.getStatus() == SessionStatus.TO_SCHEDULE) {
                s.setStatus(SessionStatus.PLANNED);
            }
        }

        if (s.getRoom() == null) {
            return;
        }
        Long roomId = s.getRoom().getId();
        if (roomId == null) {
            throw new IllegalArgumentException("room.id is required when a room is given");
        }
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room " + roomId + " not found"));
        s.setRoom(room);

        if (s.getStatus() == SessionStatus.CANCELLED) {
            return;
        }
        if (participantCount > room.getCapacity()) {
            throw new ConflictException("Room capacity exceeded (" + room.getCapacity() + ")");
        }
        if (s.getStartAt() != null
                && sessionRepository.isRoomBusy(roomId, s.getStartAt(), s.getEndAt(), excludedId)) {
            throw new ConflictException("Room " + roomId + " is already booked on this time slot");
        }
    }
}
