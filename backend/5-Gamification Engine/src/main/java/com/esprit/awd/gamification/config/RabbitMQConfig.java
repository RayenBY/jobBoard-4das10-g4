package com.esprit.awd.gamification.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declare cote MS5 (consommateur) la queue qui recoit les evenements de MS3.
 * Comme dans l'atelier, la queue est creee par le consommateur : demarrer MS5 avant le producteur.
 */
@Configuration
public class RabbitMQConfig {

    /** Exchange commun a toute la plateforme (le meme que MS2 et Student Cards). */
    public static final String EXCHANGE = "platform.events";

    /** Queue de MS5 pour l'evenement CourseCompleted (MS3). */
    public static final String GAMIFICATION_QUEUE = "gamification.queue";

    public static final String COURSE_COMPLETED_KEY = "course.completed";

    @Bean
    public Queue gamificationQueue() {
        return new Queue(GAMIFICATION_QUEUE, true); // durable
    }

    @Bean
    public TopicExchange platformEvents() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Binding courseCompletedBinding(Queue gamificationQueue, TopicExchange platformEvents) {
        return BindingBuilder.bind(gamificationQueue).to(platformEvents).with(COURSE_COMPLETED_KEY);
    }

    /** Lit le corps JSON des messages (meme convertisseur que Student Cards). */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
