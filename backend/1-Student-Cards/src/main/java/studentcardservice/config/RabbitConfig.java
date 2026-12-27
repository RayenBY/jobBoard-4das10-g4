package studentcardservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String QUEUE = "student-cards.profile-updated";

    @Bean
    TopicExchange platformEvents() {
        return new TopicExchange("platform.events");
    }

    @Bean
    Queue profileUpdatedQueue() {
        return new Queue(QUEUE);
    }

    @Bean
    Binding profileUpdatedBinding(Queue profileUpdatedQueue, TopicExchange platformEvents) {
        return BindingBuilder.bind(profileUpdatedQueue).to(platformEvents).with("profile.updated");
    }

    // Reads the JSON body into a Java object
    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
