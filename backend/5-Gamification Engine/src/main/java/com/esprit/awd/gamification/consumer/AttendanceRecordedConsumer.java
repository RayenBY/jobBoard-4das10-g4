package com.esprit.awd.gamification.consumer;

import com.esprit.awd.gamification.config.RabbitMQConfig;
import com.esprit.awd.gamification.dto.ActionRequest;
import com.esprit.awd.gamification.event.AttendanceRecordedEvent;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.ActionType;
import com.esprit.awd.gamification.service.ActionService;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/**
 * Consomme attendance.recorded (MS7) : une presence donne une action REGULARITY (points + badge Regularite).
 * Une absence ne change rien. Une meme presence (meme cle) n'est comptee qu'une fois.
 */
@Service
public class AttendanceRecordedConsumer {

    private final ActionService actionService;

    public AttendanceRecordedConsumer(ActionService actionService) {
        this.actionService = actionService;
    }

    @RabbitListener(queues = RabbitMQConfig.ATTENDANCE_QUEUE)
    public void onAttendanceRecorded(AttendanceRecordedEvent event) {
        System.out.println("Evenement attendance.recorded recu : " + event);

        if (event == null || event.userId() == null || event.userId() <= 0
                || event.sessionId() == null || event.attended() == null) {
            throw new AmqpRejectAndDontRequeueException(
                    "attendance.recorded incomplet : sessionId, userId (> 0) et attended sont obligatoires");
        }
        if (!event.attended()) {
            return; // absent : rien a recompenser
        }
        String eventId = (event.eventId() == null || event.eventId().isBlank())
                ? "attendance-" + event.sessionId() + "-" + event.userId()
                : event.eventId();
        try {
            actionService.recordAction(new ActionRequest(
                    event.userId(), ActionType.REGULARITY, event.teamId(), eventId, null));
        } catch (InvalidRequestException e) {
            throw new AmqpRejectAndDontRequeueException(e.getMessage(), e);
        }
    }
}
