package com.esprit.awd.gamification.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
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

    /** Messages rejetes : exchange et queue "morte" (dead-letter) qui les conserve pour analyse. */
    public static final String DEAD_LETTER_EXCHANGE = "gamification.dlx";
    public static final String DEAD_LETTER_QUEUE = "gamification.dead-letter";
    public static final String DEAD_LETTER_KEY = "dead";

    /** Queue de MS5 pour l'evenement CourseCompleted (MS3). */
    public static final String GAMIFICATION_QUEUE = "gamification.queue";

    public static final String COURSE_COMPLETED_KEY = "course.completed";

    /** Queue de MS5 pour l'evenement attendance.recorded (MS7 Scheduling). */
    public static final String ATTENDANCE_QUEUE = "gamification.attendance";

    public static final String ATTENDANCE_RECORDED_KEY = "attendance.recorded";

    /** Queue de MS5 pour l'evenement feedback.survey.completed (MS6 Group Feedback). */
    public static final String FEEDBACK_QUEUE = "gamification.feedback";

    public static final String SURVEY_COMPLETED_KEY = "feedback.survey.completed";

    @Bean
    public Queue gamificationQueue() {
        return withDeadLetter(QueueBuilder.durable(GAMIFICATION_QUEUE));
    }

    @Bean
    public Queue attendanceQueue() {
        return withDeadLetter(QueueBuilder.durable(ATTENDANCE_QUEUE));
    }

    @Bean
    public Queue feedbackQueue() {
        return withDeadLetter(QueueBuilder.durable(FEEDBACK_QUEUE));
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE);
    }

    @Bean
    public Queue deadLetterQueue() {
        return new Queue(DEAD_LETTER_QUEUE, true);
    }

    @Bean
    public Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(DEAD_LETTER_KEY);
    }

    /** Un message rejete (sans remise en file) est redirige vers la queue morte au lieu d'etre perdu. */
    private static Queue withDeadLetter(QueueBuilder builder) {
        return builder
                .withArgument("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", DEAD_LETTER_KEY)
                .build();
    }

    @Bean
    public TopicExchange platformEvents() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Binding courseCompletedBinding(Queue gamificationQueue, TopicExchange platformEvents) {
        return BindingBuilder.bind(gamificationQueue).to(platformEvents).with(COURSE_COMPLETED_KEY);
    }

    @Bean
    public Binding attendanceRecordedBinding(Queue attendanceQueue, TopicExchange platformEvents) {
        return BindingBuilder.bind(attendanceQueue).to(platformEvents).with(ATTENDANCE_RECORDED_KEY);
    }

    @Bean
    public Binding feedbackSurveyBinding(Queue feedbackQueue, TopicExchange platformEvents) {
        return BindingBuilder.bind(feedbackQueue).to(platformEvents).with(SURVEY_COMPLETED_KEY);
    }

    /**
     * Lit le corps JSON des messages (meme convertisseur que Student Cards).
     * Le type de l'objet est deduit du parametre du @RabbitListener (TypePrecedence INFERRED, valeur par defaut) :
     * l'en-tete __TypeId__ envoye par un autre service (classe absente de MS5) est donc ignore.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
