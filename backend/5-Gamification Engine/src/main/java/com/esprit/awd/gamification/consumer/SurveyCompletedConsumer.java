package com.esprit.awd.gamification.consumer;

import com.esprit.awd.gamification.config.RabbitMQConfig;
import com.esprit.awd.gamification.event.SurveyCompletedEvent;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.service.TeamBonusService;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

/**
 * Consomme feedback.survey.completed (MS6) : quand un sondage est cloture, l'equipe du groupe recoit des points.
 * Un message incomplet ou pour une equipe inconnue est rejete vers la queue morte ; un meme eventId n'est applique qu'une fois.
 */
@Service
public class SurveyCompletedConsumer {

    private final TeamBonusService teamBonusService;

    public SurveyCompletedConsumer(TeamBonusService teamBonusService) {
        this.teamBonusService = teamBonusService;
    }

    @RabbitListener(queues = RabbitMQConfig.FEEDBACK_QUEUE)
    public void onSurveyCompleted(SurveyCompletedEvent event) {
        System.out.println("Evenement feedback.survey.completed recu : " + event);
        try {
            int points = teamBonusService.awardSurveyBonus(event);
            System.out.println("Points d'equipe attribues : " + points);
        } catch (InvalidRequestException | NoSuchElementException e) {
            throw new AmqpRejectAndDontRequeueException(e.getMessage(), e);
        }
    }
}
