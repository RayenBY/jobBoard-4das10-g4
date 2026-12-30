package com.esprit.awd.gamification;

import com.esprit.awd.gamification.config.RabbitMQConfig;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests sans broker : declaration de la queue de l'evenement feedback.survey.completed. */
class FeedbackQueueConfigTests {

    private final RabbitMQConfig config = new RabbitMQConfig();

    @Test
    void feedbackQueueIsDurableAndHasADeadLetterQueue() {
        Queue queue = config.feedbackQueue();
        assertEquals("gamification.feedback", queue.getName());
        assertTrue(queue.isDurable());
        assertEquals("gamification.dlx", queue.getArguments().get("x-dead-letter-exchange"));
        assertEquals("dead", queue.getArguments().get("x-dead-letter-routing-key"));
    }

    @Test
    void feedbackQueueIsBoundToPlatformEventsWithSurveyCompletedKey() {
        Binding binding = config.feedbackSurveyBinding(config.feedbackQueue(), config.platformEvents());
        assertEquals("feedback.survey.completed", binding.getRoutingKey());
        assertEquals("gamification.feedback", binding.getDestination());
        assertEquals("platform.events", binding.getExchange());
    }
}
