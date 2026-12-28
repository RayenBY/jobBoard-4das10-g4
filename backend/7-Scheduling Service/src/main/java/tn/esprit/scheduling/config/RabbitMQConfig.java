package tn.esprit.scheduling.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "platform.events";

    // Published by MS7
    public static final String ATTENDANCE_RECORDED_KEY = "attendance.recorded";
    public static final String SESSION_COMPLETED_KEY = "session.completed";

    // Consumed by MS7
    public static final String GROUP_PUBLISHED_KEY = "group.published";
    public static final String GROUP_PUBLISHED_QUEUE = "scheduling.group-published";
    public static final String DEAD_LETTER_QUEUE = "scheduling.dead-letter";

    @Bean
    public TopicExchange platformEvents() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue groupPublishedQueue() {
        // A rejected message goes to the dead-letter queue instead of being lost
        return QueueBuilder.durable(GROUP_PUBLISHED_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(DEAD_LETTER_QUEUE)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return new Queue(DEAD_LETTER_QUEUE, true);
    }

    @Bean
    public Binding groupPublishedBinding(Queue groupPublishedQueue, TopicExchange platformEvents) {
        return BindingBuilder.bind(groupPublishedQueue).to(platformEvents).with(GROUP_PUBLISHED_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}