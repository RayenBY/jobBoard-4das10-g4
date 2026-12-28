package tn.esprit.scheduling.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Same names as in MS5
    public static final String EXCHANGE = "platform.events";
    public static final String ATTENDANCE_RECORDED_KEY = "attendance.recorded";

    @Bean
    public TopicExchange platformEvents() {
        return new TopicExchange(EXCHANGE);
    }

    // Sends the event as JSON
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}