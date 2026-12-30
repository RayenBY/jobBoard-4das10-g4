package tn.university.ms3.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQPublisherConfig {

    public static final String PLATFORM_EVENTS_EXCHANGE = "platform.events";
    public static final String COURSE_COMPLETED_ROUTING_KEY = "course.completed";
    public static final String GROUP_PUBLISHED_ROUTING_KEY = "group.published";

    @Bean
    public TopicExchange platformEventsExchange() {
        return new TopicExchange(PLATFORM_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMandatory(true);
        return template;
    }
}
