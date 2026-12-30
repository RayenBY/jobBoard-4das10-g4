package tn.university.ms3.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tn.university.ms3.config.RabbitMQPublisherConfig;
import tn.university.ms3.entity.OutboxEvent;
import tn.university.ms3.entity.OutboxEventStatus;
import tn.university.ms3.repository.OutboxEventRepository;

@Service
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final OutboxEventStateService outboxEventStateService;
    private final RabbitTemplate rabbitTemplate;
    private final long confirmTimeoutMillis;
    private final long retryInitialDelaySeconds;
    private final long retryMaxDelaySeconds;

    public OutboxPublisher(OutboxEventRepository outboxEventRepository,
                           OutboxEventStateService outboxEventStateService,
                           RabbitTemplate rabbitTemplate,
                           @Value("${ms3.outbox.confirm-timeout:5000}") long confirmTimeoutMillis,
                           @Value("${ms3.outbox.retry-initial-delay-seconds:1}") long retryInitialDelaySeconds,
                           @Value("${ms3.outbox.retry-max-delay-seconds:60}") long retryMaxDelaySeconds) {
        this.outboxEventRepository = outboxEventRepository;
        this.outboxEventStateService = outboxEventStateService;
        this.rabbitTemplate = rabbitTemplate;
        this.confirmTimeoutMillis = confirmTimeoutMillis;
        this.retryInitialDelaySeconds = retryInitialDelaySeconds;
        this.retryMaxDelaySeconds = retryMaxDelaySeconds;
    }

    @Scheduled(fixedDelayString = "${ms3.outbox.poll-interval:1000}")
    public void publishPendingEvents() {
        for (OutboxEvent event : outboxEventRepository
                .findTop100ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        OutboxEventStatus.PENDING, LocalDateTime.now())) {
            publish(event);
        }
    }

    void publish(OutboxEvent event) {
        try {
            CorrelationData correlationData = new CorrelationData(event.getEventId());
            MessageProperties properties = new MessageProperties();
            properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            properties.setContentEncoding(StandardCharsets.UTF_8.name());
            Message message = new Message(event.getPayload().getBytes(StandardCharsets.UTF_8), properties);
            rabbitTemplate.send(RabbitMQPublisherConfig.PLATFORM_EVENTS_EXCHANGE,
                    routingKey(event), message, correlationData);

            CorrelationData.Confirm confirm = correlationData.getFuture()
                    .get(confirmTimeoutMillis, TimeUnit.MILLISECONDS);
            if (!confirm.isAck()) {
                throw new IllegalStateException("RabbitMQ rejected publication: " + confirm.getReason());
            }
            if (correlationData.getReturned() != null) {
                throw new IllegalStateException("RabbitMQ returned an unroutable message");
            }
            outboxEventStateService.markPublished(event.getId());
        } catch (Exception exception) {
            long nextAttempt = retryDelaySeconds(event.getAttemptCount() + 1);
            String message = exception.getMessage() == null
                    ? exception.getClass().getSimpleName() : exception.getMessage();
            outboxEventStateService.scheduleRetry(event, message,
                    LocalDateTime.now().plusSeconds(nextAttempt));
        }
    }

    private String routingKey(OutboxEvent event) {
        return GroupPublicationService.EVENT_TYPE.equals(event.getEventType())
                ? RabbitMQPublisherConfig.GROUP_PUBLISHED_ROUTING_KEY
                : RabbitMQPublisherConfig.COURSE_COMPLETED_ROUTING_KEY;
    }

    long retryDelaySeconds(int attemptNumber) {
        int exponent = Math.min(Math.max(attemptNumber - 1, 0), 30);
        long multiplier = 1L << exponent;
        long delay;
        try {
            delay = Math.multiplyExact(retryInitialDelaySeconds, multiplier);
        } catch (ArithmeticException exception) {
            delay = retryMaxDelaySeconds;
        }
        return Math.min(delay, retryMaxDelaySeconds);
    }
}
