package tn.esprit.scheduling.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.config.RabbitMQConfig;
import tn.esprit.scheduling.event.GroupPublishedEvent;
import tn.esprit.scheduling.model.*;
import tn.esprit.scheduling.repository.ParticipantRepository;
import tn.esprit.scheduling.repository.SessionRepository;

@Service
@RequiredArgsConstructor
public class GroupPublishedConsumer {

    private static final Logger log = LoggerFactory.getLogger(GroupPublishedConsumer.class);

    private final SessionRepository sessionRepository;
    private final ParticipantRepository participantRepository;

    @RabbitListener(queues = RabbitMQConfig.GROUP_PUBLISHED_QUEUE)
    @Transactional
    public void onGroupPublished(GroupPublishedEvent event) {
        if (event == null || event.groupId() == null || event.courseId() == null
                || event.studentIds() == null || event.studentIds().isEmpty()) {
            throw new AmqpRejectAndDontRequeueException("group.published is incomplete: " + event);
        }
        log.info("Event group.published received: {}", event);

        // One kickoff meeting per group, waiting for a date
        Session kickoff = sessionRepository
                .findFirstByGroupIdAndType(event.groupId(), SessionType.KICKOFF)
                .orElseGet(() -> createKickoff(event));

        for (Long userId : event.studentIds()) {
            if (!participantRepository.existsBySessionIdAndUserId(kickoff.getId(), userId)) {
                Participant p = new Participant();
                p.setSessionId(kickoff.getId());
                p.setUserId(userId);
                participantRepository.save(p);
            }
        }
    }

    private Session createKickoff(GroupPublishedEvent event) {
        Session s = new Session();
        s.setTitle("Kickoff - " + event.name());
        s.setType(SessionType.KICKOFF);
        s.setStatus(SessionStatus.TO_SCHEDULE);
        s.setGroupId(event.groupId());
        s.setCourseId(event.courseId());
        s.setOrganizerId(event.tutorId() != null ? event.tutorId() : event.studentIds().get(0));
        return sessionRepository.save(s);
    }
}