package com.awd.feedback.producer;

import com.awd.feedback.config.RabbitConfig;
import com.awd.feedback.event.SurveyCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class SurveyEventProducer {

    private static final Logger log = LoggerFactory.getLogger(SurveyEventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public SurveyEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // Si RabbitMQ est arrete, le sondage reste enregistre : seul le message est perdu (log)
    public void publishSurveyCompleted(SurveyCompletedEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.SURVEY_COMPLETED, event);
            log.info("Evenement {} publie pour le sondage {}", RabbitConfig.SURVEY_COMPLETED, event.surveyId());
        } catch (AmqpException ex) {
            log.warn("Evenement {} non publie pour le sondage {} : {}",
                    RabbitConfig.SURVEY_COMPLETED, event.surveyId(), ex.getMessage());
        }
    }
}