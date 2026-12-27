package com.esprit.awd.gamification;

import com.esprit.awd.gamification.config.RabbitMQConfig;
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
}
