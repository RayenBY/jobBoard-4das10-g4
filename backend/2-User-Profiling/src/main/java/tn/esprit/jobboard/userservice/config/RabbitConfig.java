package tn.esprit.jobboard.userservice.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "platform.events";
    public static final String PROFILE_UPDATED = "profile.updated";

    /** Exchange shared by the whole team. The queue is created by the consumer (Student Cards). */
    @Bean
    TopicExchange platformEvents() {
        return new TopicExchange(EXCHANGE);
    }

    /** Writes the Java object as JSON in the message. */
    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
