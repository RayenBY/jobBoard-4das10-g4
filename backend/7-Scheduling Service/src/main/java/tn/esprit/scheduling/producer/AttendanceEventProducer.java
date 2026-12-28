package tn.esprit.scheduling.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import tn.esprit.scheduling.config.RabbitMQConfig;
import tn.esprit.scheduling.event.AttendanceRecordedEvent;

@Service
public class AttendanceEventProducer {

    private static final Logger log = LoggerFactory.getLogger(AttendanceEventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public AttendanceEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void attendanceRecorded(Long sessionId, Long userId) {
        AttendanceRecordedEvent event = new AttendanceRecordedEvent(
                "attendance-" + sessionId + "-" + userId, sessionId, userId, true, null);
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE, RabbitMQConfig.ATTENDANCE_RECORDED_KEY, event);
            log.info("Event attendance.recorded published: {}", event);
        } catch (AmqpException ex) {
            // RabbitMQ is down: attendance stays saved, only the message is lost
            log.error("Could not publish {}: {}", event, ex.getMessage());
        }
    }
}