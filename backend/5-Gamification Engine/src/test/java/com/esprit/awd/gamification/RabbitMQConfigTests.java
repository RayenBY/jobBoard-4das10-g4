package com.esprit.awd.gamification;

import com.esprit.awd.gamification.config.RabbitMQConfig;
import com.esprit.awd.gamification.consumer.CourseCompletedConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests sans broker : on verifie la declaration de la queue et le consommateur. */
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

    @Test
    void consumerAcceptsAMessageWithoutContentType() {
        Message message = new Message("Cours termine par l'etudiant 1".getBytes(StandardCharsets.UTF_8),
                new MessageProperties());
        assertDoesNotThrow(() -> new CourseCompletedConsumer().recevoirNotification(message));
    }

    @Test
    void bodyIsReadAsUtf8Text() {
        Message message = new Message("Etudiant \u00e9l\u00e8ve".getBytes(StandardCharsets.UTF_8),
                new MessageProperties());
        assertEquals("Etudiant \u00e9l\u00e8ve", CourseCompletedConsumer.lireTexte(message));
    }
}
