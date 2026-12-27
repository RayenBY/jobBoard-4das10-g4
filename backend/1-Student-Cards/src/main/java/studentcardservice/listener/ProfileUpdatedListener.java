package studentcardservice.listener;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import studentcardservice.config.RabbitConfig;
import studentcardservice.entity.ProcessedEvent;
import studentcardservice.event.ProfileUpdatedEvent;
import studentcardservice.repository.CardRepository;
import studentcardservice.repository.ProcessedEventRepository;

@Component
public class ProfileUpdatedListener {

    private final CardRepository cardRepository;
    private final ProcessedEventRepository processedEvents;

    public ProfileUpdatedListener(CardRepository cardRepository, ProcessedEventRepository processedEvents) {
        this.cardRepository = cardRepository;
        this.processedEvents = processedEvents;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE)
    @Transactional
    public void onProfileUpdated(ProfileUpdatedEvent event) {
        if (event.eventId() == null || event.profileId() == null
                || event.firstName() == null || event.lastName() == null) {
            throw new AmqpRejectAndDontRequeueException("Incomplete profile.updated message");
        }
        if (processedEvents.existsById(event.eventId())) {
            return; // already handled
        }
        cardRepository.findByUserId(String.valueOf(event.profileId())).ifPresent(card -> {
            card.setFullName(event.firstName() + " " + event.lastName());
            card.setPhotoUrl(event.avatarUrl());
        });
        ProcessedEvent processed = new ProcessedEvent();
        processed.setEventId(event.eventId());
        processed.setEventType("PROFILE_UPDATED");
        processedEvents.save(processed);
    }
}
