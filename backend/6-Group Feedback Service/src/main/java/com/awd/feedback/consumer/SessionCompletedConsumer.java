package com.awd.feedback.consumer;

import com.awd.feedback.config.RabbitConfig;
import com.awd.feedback.event.SessionCompletedEvent;
import com.awd.feedback.model.Survey;
import com.awd.feedback.repository.SurveyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class SessionCompletedConsumer {

    private static final Logger log = LoggerFactory.getLogger(SessionCompletedConsumer.class);

    private final SurveyRepository surveyRepository;

    public SessionCompletedConsumer(SurveyRepository surveyRepository) {
        this.surveyRepository = surveyRepository;
    }

    @RabbitListener(queues = RabbitConfig.SESSION_QUEUE)
    public void onSessionCompleted(SessionCompletedEvent event) {
        if (event == null || event.eventId() == null || event.groupId() == null) {
            throw new AmqpRejectAndDontRequeueException("session.completed incomplet : " + event);
        }
        log.info("Evenement session.completed recu : {}", event);

        // Le meme message recu deux fois ne cree qu'un seul sondage
        if (surveyRepository.existsByEventId(event.eventId())) {
            return;
        }
        Survey survey = new Survey("Feedback - " + event.title(), "Group " + event.groupId());
        survey.setEventId(event.eventId());
        surveyRepository.save(survey);
        log.info("Sondage cree pour le groupe {}", event.groupId());
    }
}