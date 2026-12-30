package tn.university.ms3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.university.ms3.config.RabbitMQPublisherConfig;
import tn.university.ms3.entity.OutboxEvent;
import tn.university.ms3.repository.OutboxEventRepository;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock private OutboxEventRepository outboxEventRepository;
    @Mock private OutboxEventStateService outboxEventStateService;
    @Mock private RabbitTemplate rabbitTemplate;
    private OutboxPublisher outboxPublisher;

    @BeforeEach
    void setUp() {
        outboxPublisher = new OutboxPublisher(outboxEventRepository, outboxEventStateService,
                rabbitTemplate, 100, 1, 60);
    }

    @Test
    void confirmedRoutedMessageMarksOutboxAsPublished() throws Exception {
        OutboxEvent event = event();
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(true, "ack"));
            return null;
        }).when(rabbitTemplate).send(eq(RabbitMQPublisherConfig.PLATFORM_EVENTS_EXCHANGE),
                eq(RabbitMQPublisherConfig.COURSE_COMPLETED_ROUTING_KEY), any(), any(CorrelationData.class));

        outboxPublisher.publish(event);

        verify(rabbitTemplate).send(eq("platform.events"), eq("course.completed"), any(), any());
        verify(outboxEventStateService).markPublished(12L);
        verify(outboxEventStateService, never()).scheduleRetry(any(), any(), any());
    }

    @Test
    void groupPublishedUsesItsOwnRoutingKey() {
        OutboxEvent event = event();
        event.setEventType("GroupPublished");

        outboxPublisher.publish(event);

        verify(rabbitTemplate).send(eq("platform.events"), eq("group.published"), any(), any());
    }

    @Test
    void rabbitFailureLeavesEventPendingAndSchedulesRetry() {
        OutboxEvent event = event();
        org.mockito.Mockito.doThrow(new IllegalStateException("broker unavailable"))
                .when(rabbitTemplate).send(eq("platform.events"), eq("course.completed"), any(), any());

        outboxPublisher.publish(event);

        verify(outboxEventStateService).scheduleRetry(eq(event), eq("broker unavailable"), any());
        verify(outboxEventStateService, never()).markPublished(any());
    }

    @Test
    void returnedUnroutableMessageIsNotMarkedPublished() {
        OutboxEvent event = event();
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.setReturned(new ReturnedMessage(
                    new Message(new byte[0], new MessageProperties()), 312, "NO_ROUTE",
                    "platform.events", "course.completed"));
            correlation.getFuture().complete(new CorrelationData.Confirm(true, "ack"));
            return null;
        }).when(rabbitTemplate).send(eq("platform.events"), eq("course.completed"), any(),
                any(CorrelationData.class));

        outboxPublisher.publish(event);

        verify(outboxEventStateService).scheduleRetry(eq(event), eq("RabbitMQ returned an unroutable message"), any());
        verify(outboxEventStateService, never()).markPublished(any());
    }

    @Test
    void retryDelayDoublesAndCapsAtSixtySeconds() {
        assertEquals(1, outboxPublisher.retryDelaySeconds(1));
        assertEquals(2, outboxPublisher.retryDelaySeconds(2));
        assertEquals(60, outboxPublisher.retryDelaySeconds(7));
        assertEquals(60, outboxPublisher.retryDelaySeconds(20));
    }

    private OutboxEvent event() {
        OutboxEvent event = new OutboxEvent();
        ReflectionTestUtils.setField(event, "id", 12L);
        event.setEventId("9f86d081-884c-4d65-9a2c-1f6d173b5c2a");
        event.setPayload("{\"eventId\":\"9f86d081-884c-4d65-9a2c-1f6d173b5c2a\"}");
        return event;
    }
}
