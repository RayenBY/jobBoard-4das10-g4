package tn.esprit.jobboard.userservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tn.esprit.jobboard.userservice.config.RabbitConfig;

/** Sends the events of this service to RabbitMQ. */
@Component
public class ProfileEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ProfileEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public ProfileEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * AFTER_COMMIT: the message is sent only when the profile is really saved in the database.
     * If RabbitMQ is stopped, the profile stays saved and the message is lost (only logged).
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onProfileUpdated(ProfileUpdatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.PROFILE_UPDATED, event);
            log.info("Event {} published for profile {} (eventId {})",
                    RabbitConfig.PROFILE_UPDATED, event.profileId(), event.eventId());
        } catch (AmqpException ex) {
            log.warn("Event {} not published for profile {}: {}",
                    RabbitConfig.PROFILE_UPDATED, event.profileId(), ex.getMessage());
        }
    }
}
