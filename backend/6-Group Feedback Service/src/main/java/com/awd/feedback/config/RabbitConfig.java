package com.awd.feedback.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    // Exchange commun a toute l'equipe
    public static final String EXCHANGE = "platform.events";
    public static final String SURVEY_COMPLETED = "feedback.survey.completed";

    // Evenement de MS7 consomme par MS6
    public static final String SESSION_COMPLETED = "session.completed";
    public static final String SESSION_QUEUE = "feedback.session-completed";
    public static final String DEAD_LETTER_QUEUE = "feedback.dead-letter";

    @Bean
    TopicExchange platformEvents() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    Queue sessionCompletedQueue() {
        return QueueBuilder.durable(SESSION_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(DEAD_LETTER_QUEUE)
                .build();
    }

    @Bean
    Queue deadLetterQueue() {
        return new Queue(DEAD_LETTER_QUEUE, true);
    }

    @Bean
    Binding sessionCompletedBinding(Queue sessionCompletedQueue, TopicExchange platformEvents) {
        return BindingBuilder.bind(sessionCompletedQueue).to(platformEvents).with(SESSION_COMPLETED);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}