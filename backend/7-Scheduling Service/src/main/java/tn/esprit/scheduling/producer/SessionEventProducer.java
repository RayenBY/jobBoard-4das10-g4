package tn.esprit.scheduling.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import tn.esprit.scheduling.config.RabbitMQConfig;
import tn.esprit.scheduling.event.SessionCompletedEvent;
import tn.esprit.scheduling.model.Session;

@Service
public class SessionEventProducer {

    private static final Logger log = LoggerFactory.getLogger(SessionEventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public SessionEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sessionCompleted(Session s) {
        SessionCompletedEvent event = new SessionCompletedEvent(
                "session-" + s.getId() + "-" + s.getEndAt(),
                s.getId(), s.getGroupId(), s.getCourseId(), s.getTitle());
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE, RabbitMQConfig.SESSION_COMPLETED_KEY, event);
            log.info("Event session.completed published: {}", event);
        } catch (AmqpException ex) {
            log.error("Could not publish {}: {}", event, ex.getMessage());
        }
    }
}