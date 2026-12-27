package com.esprit.awd.gamification.consumer;

import com.esprit.awd.gamification.config.RabbitMQConfig;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

/**
 * Consommateur de la queue gamification.queue (equivalent du JobConsumer de l'atelier).
 * Version atelier : affiche le message recu dans la console.
 * Le corps est lu en texte UTF-8, quel que soit le type de contenu du message.
 */
@Service
public class CourseCompletedConsumer {

    @RabbitListener(queues = RabbitMQConfig.GAMIFICATION_QUEUE)
    public void recevoirNotification(Message message) {
        System.out.println("===========================");
        System.out.println(" NOUVELLE NOTIFICATION ");
        System.out.println("===========================");
        System.out.println(lireTexte(message));
        System.out.println("===========================");
    }

    /** Corps du message en texte UTF-8. */
    public static String lireTexte(Message message) {
        return new String(message.getBody(), StandardCharsets.UTF_8);
    }
}
