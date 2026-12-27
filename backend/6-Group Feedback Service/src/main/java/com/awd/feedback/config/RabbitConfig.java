package com.awd.feedback.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    // Exchange commun a toute l'equipe (memes noms que MS1 et MS2)
    public static final String EXCHANGE = "platform.events";
    public static final String SURVEY_COMPLETED = "feedback.survey.completed";

    @Bean
    TopicExchange platformEvents() {
        return new TopicExchange(EXCHANGE);
    }

    // Ecrit l'objet Java en JSON dans le message
    // Jackson2JsonMessageConverter : la version compatible avec Spring Boot 3.3 (MS6)
    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}