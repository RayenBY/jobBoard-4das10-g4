package com.esprit.awd.gamification.consumer;

import com.esprit.awd.gamification.config.RabbitMQConfig;
import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.event.CourseCompletedEvent;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.service.GamificationService;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Consomme l'evenement CourseCompleted (MS3) : attribue des points a l'etudiant, ce qui met a jour
 * son niveau et ses badges. Un eventId deja traite est ignore (idempotence geree par addPoints).
 */
@Service
public class CourseCompletedConsumer {

    static final String REASON = "COURSE_COMPLETED";

    private final GamificationService gamificationService;
    private final int points;

    public CourseCompletedConsumer(GamificationService gamificationService,
                                   @Value("${gamification.course-completed-points:50}") int points) {
        this.gamificationService = gamificationService;
        this.points = points;
    }

    @RabbitListener(queues = RabbitMQConfig.GAMIFICATION_QUEUE)
    public void onCourseCompleted(CourseCompletedEvent event) {
        System.out.println("Evenement CourseCompleted recu : " + event);

        if (event == null || event.eventId() == null || event.eventId().isBlank()
                || event.studentId() == null || event.studentId() <= 0) {
            // message inutilisable : inutile de le rejouer
            throw new AmqpRejectAndDontRequeueException(
                    "CourseCompleted incomplet : eventId et studentId (> 0) sont obligatoires");
        }
        try {
            gamificationService.addPoints(new AddPointsRequest(
                    event.studentId(), points, REASON, event.eventId(), event.teamId()));
        } catch (InvalidRequestException e) {
            throw new AmqpRejectAndDontRequeueException(e.getMessage(), e);
        }
    }
}
