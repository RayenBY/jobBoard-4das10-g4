package com.esprit.awd.gamification;

import com.esprit.awd.gamification.config.RabbitMQConfig;
import com.esprit.awd.gamification.event.AttendanceRecordedEvent;
import com.esprit.awd.gamification.event.CourseCompletedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.MessageConverter;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests sans broker : declaration de la queue et lecture du JSON. */
class RabbitMQConfigTests {

    private final RabbitMQConfig config = new RabbitMQConfig();

    @Test
    void queueIsDurableAndNamedAsInTheDocument() {
        Queue queue = config.gamificationQueue();
        assertEquals("gamification.queue", queue.getName());
        assertTrue(queue.isDurable());
    }

    @Test
    void queueIsBoundToPlatformEventsWithCourseCompletedKey() {
        TopicExchange exchange = config.platformEvents();
        Binding binding = config.courseCompletedBinding(config.gamificationQueue(), exchange);
        assertEquals("platform.events", exchange.getName());
        assertEquals("course.completed", binding.getRoutingKey());
        assertEquals("gamification.queue", binding.getDestination());
    }

    private Object convert(String json) {
        MessageConverter converter = config.jsonMessageConverter();
        MessageProperties properties = new MessageProperties();
        properties.setContentType("application/json");
        properties.setInferredArgumentType(CourseCompletedEvent.class);
        return converter.fromMessage(new Message(json.getBytes(StandardCharsets.UTF_8), properties));
    }

    @Test
    void jsonBodyIsConvertedToTheEvent() {
        Object result = convert("{\"eventId\":\"c1\",\"studentId\":1,\"courseId\":10}");
        CourseCompletedEvent event = (CourseCompletedEvent) result;
        assertEquals("c1", event.eventId());
        assertEquals(1L, event.studentId());
        assertEquals(10L, event.courseId());
        assertNull(event.teamId());
    }

    @Test
    void unknownJsonFieldsAreIgnored() {
        CourseCompletedEvent event = (CourseCompletedEvent) convert(
                "{\"eventId\":\"c2\",\"studentId\":2,\"courseTitle\":\"Java\",\"teamId\":4}");
        assertEquals(2L, event.studentId());
        assertEquals(4L, event.teamId());
    }

    @Test
    void attendanceQueueIsDurableAndBoundWithAttendanceKey() {
        Queue queue = config.attendanceQueue();
        Binding binding = config.attendanceRecordedBinding(queue, config.platformEvents());
        assertEquals("gamification.attendance", queue.getName());
        assertTrue(queue.isDurable());
        assertEquals("attendance.recorded", binding.getRoutingKey());
        assertEquals("gamification.attendance", binding.getDestination());
    }

    @Test
    void attendanceJsonIsConvertedToTheEvent() {
        MessageProperties properties = new MessageProperties();
        properties.setContentType("application/json");
        properties.setInferredArgumentType(AttendanceRecordedEvent.class);
        String json = "{\"sessionId\":7,\"userId\":3,\"attended\":true,\"startAt\":\"2026-12-28T10:00\"}";
        AttendanceRecordedEvent event = (AttendanceRecordedEvent) config.jsonMessageConverter()
                .fromMessage(new Message(json.getBytes(StandardCharsets.UTF_8), properties));
        assertEquals(3L, event.userId());
        assertEquals(Boolean.TRUE, event.attended());
        assertEquals("7", String.valueOf(event.sessionId()));
        assertNull(event.eventId());
    }

    @Test
    void mainQueuesRedirectRejectedMessagesToTheDeadLetterQueue() {
        for (Queue queue : new Queue[] {config.gamificationQueue(), config.attendanceQueue()}) {
            assertTrue(queue.isDurable());
            assertEquals("gamification.dlx", queue.getArguments().get("x-dead-letter-exchange"));
            assertEquals("dead", queue.getArguments().get("x-dead-letter-routing-key"));
        }
    }

    @Test
    void deadLetterQueueIsDurableAndBoundToTheDeadLetterExchange() {
        Queue deadLetter = config.deadLetterQueue();
        Binding binding = config.deadLetterBinding(deadLetter, config.deadLetterExchange());
        assertEquals("gamification.dead-letter", deadLetter.getName());
        assertTrue(deadLetter.isDurable());
        assertEquals("gamification.dlx", config.deadLetterExchange().getName());
        assertEquals("dead", binding.getRoutingKey());
        assertEquals("gamification.dead-letter", binding.getDestination());
    }
}
