package tn.university.ms3.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.entity.GroupMember;
import tn.university.ms3.entity.OutboxEvent;
import tn.university.ms3.entity.OutboxEventStatus;
import tn.university.ms3.entity.StudyGroup;
import tn.university.ms3.event.GroupPublishedEvent;
import tn.university.ms3.repository.GroupMemberRepository;
import tn.university.ms3.repository.OutboxEventRepository;
import tn.university.ms3.repository.StudyGroupRepository;
import tn.university.ms3.security.CurrentUser;

/** Announces a group to MS7. The event goes through the outbox, like CourseCompleted. */
@Service
public class GroupPublicationService {

    public static final String EVENT_TYPE = "GroupPublished";

    private final StudyGroupRepository studyGroupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public GroupPublicationService(StudyGroupRepository studyGroupRepository,
                                   GroupMemberRepository groupMemberRepository,
                                   OutboxEventRepository outboxEventRepository,
                                   ObjectMapper objectMapper) {
        this.studyGroupRepository = studyGroupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    /** Can be repeated: MS7 keeps one kickoff per group and only adds the missing participants. */
    @Transactional
    public void publish(Long groupId) {
        StudyGroup group = studyGroupRepository.findWithCourseById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Study group not found"));
        CurrentUser.requireCourseOwner(group.getCourse());

        // Every member is a student, whatever the role: only students have a profile in MS2
        List<Long> studentIds = groupMemberRepository.findByStudyGroupId(groupId).stream()
                .map(GroupMember::getUserId)
                .toList();
        if (studentIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The group has no students");
        }

        String eventId = UUID.randomUUID().toString();
        GroupPublishedEvent event = new GroupPublishedEvent(eventId, group.getId(), group.getCourse().getId(),
                group.getName(), group.getCourse().getTutorId(), studentIds);
        LocalDateTime now = LocalDateTime.now();
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setEventId(eventId);
        outboxEvent.setEventType(EVENT_TYPE);
        try {
            outboxEvent.setPayload(objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize GroupPublished event", exception);
        }
        outboxEvent.setStatus(OutboxEventStatus.PENDING);
        outboxEvent.setCreatedAt(now);
        outboxEvent.setNextAttemptAt(now);
        outboxEventRepository.save(outboxEvent);
    }
}
