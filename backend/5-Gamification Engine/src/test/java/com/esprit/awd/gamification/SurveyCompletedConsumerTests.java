package com.esprit.awd.gamification;

import com.esprit.awd.gamification.config.RabbitMQConfig;
import com.esprit.awd.gamification.consumer.SurveyCompletedConsumer;
import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.event.SurveyCompletedEvent;
import com.esprit.awd.gamification.model.Team;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamBonusRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import com.esprit.awd.gamification.service.GamificationService;
import com.esprit.awd.gamification.service.TeamService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Lot 7 : evenement feedback.survey.completed de MS6. On appelle directement le consommateur : aucun RabbitMQ necessaire. */
@SpringBootTest
@ActiveProfiles("h2")
class SurveyCompletedConsumerTests {

    @Autowired
    private SurveyCompletedConsumer consumer;
    @Autowired
    private TeamService teamService;
    @Autowired
    private GamificationService service;
    @Autowired
    private TeamRepository teamRepository;
    @Autowired
    private TeamBonusRepository teamBonusRepository;
    @Autowired
    private PointTransactionRepository transactionRepository;
    @Autowired
    private StudentBadgeRepository studentBadgeRepository;
    @Autowired
    private StudentGamificationRepository studentRepository;

    @BeforeEach
    @AfterEach
    void clean() {
        teamBonusRepository.deleteAll();
        studentBadgeRepository.deleteAll();
        transactionRepository.deleteAll();
        studentRepository.deleteAll();
        teamRepository.deleteAll();
    }

    private void team(long id, String name) {
        teamRepository.save(new Team(id, name, null));
    }

    private static SurveyCompletedEvent survey(String eventId, String group, long responses, double average) {
        return new SurveyCompletedEvent(eventId, 1L, group, responses, average);
    }

    private int teamTotal(long id) {
        return teamService.getTeamDetails(id).totalPoints();
    }

    @Test
    void closedSurveyGivesPointsToTheTeam() {
        team(8801L, "T7 Les Aigles");
        consumer.onSurveyCompleted(survey("s-1", "T7 Les Aigles", 4, 4.5));
        assertEquals(45, teamTotal(8801L));
    }

    @Test
    void bonusIsAddedToTheMembersPoints() {
        team(8802L, "T7 Les Lions");
        service.addPoints(new AddPointsRequest(8001L, 20, "TEST", null, 8802L));
        consumer.onSurveyCompleted(survey("s-2", "T7 Les Lions", 3, 3.0));
        assertEquals(50, teamTotal(8802L));
    }

    @Test
    void sameEventIsAppliedOnlyOnce() {
        team(8803L, "T7 Les Loups");
        consumer.onSurveyCompleted(survey("s-3", "T7 Les Loups", 2, 4.0));
        consumer.onSurveyCompleted(survey("s-3", "T7 Les Loups", 2, 4.0));
        assertEquals(40, teamTotal(8803L));
        assertEquals(1, teamBonusRepository.count());
    }

    @Test
    void teamIsFoundIgnoringCaseAndSurroundingSpaces() {
        team(8804L, "T7 Les Ours");
        consumer.onSurveyCompleted(survey("s-4", "  t7 LES ours ", 1, 5.0));
        assertEquals(50, teamTotal(8804L));
    }

    @Test
    void teamIsFoundByItsNumberWhenTheNameDiffers() {
        team(8805L, "Les Requins");
        consumer.onSurveyCompleted(survey("s-5", "Equipe 8805", 1, 2.0));
        assertEquals(20, teamTotal(8805L));
        team(8806L, "Les Dauphins");
        consumer.onSurveyCompleted(survey("s-6", "groupe 8806", 1, 3.0));
        assertEquals(30, teamTotal(8806L));
    }

    @Test
    void unknownTeamIsRejected() {
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(survey("s-7", "Equipe inconnue", 2, 4.0)));
        assertEquals(0, teamBonusRepository.count());
    }

    @Test
    void incompleteOrInvalidMessagesAreRejected() {
        team(8807L, "T7 Les Faucons");
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.onSurveyCompleted(null));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(survey(null, "T7 Les Faucons", 1, 4.0)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(survey("  ", "T7 Les Faucons", 1, 4.0)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(survey("s-8", null, 1, 4.0)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(survey("s-8", " ", 1, 4.0)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(new SurveyCompletedEvent("s-8", null, "T7 Les Faucons", 1L, 4.0)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(new SurveyCompletedEvent("s-8", 1L, "T7 Les Faucons", null, 4.0)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(new SurveyCompletedEvent("s-8", 1L, "T7 Les Faucons", 1L, null)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(survey("s-8", "T7 Les Faucons", -1, 4.0)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(survey("s-8", "T7 Les Faucons", 1, 6.0)));
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> consumer.onSurveyCompleted(survey("s-8", "T7 Les Faucons", 1, -0.5)));
        assertEquals(0, teamBonusRepository.count());
    }

    @Test
    void surveyWithoutResponsesGivesNoPoints() {
        team(8808L, "T7 Les Hiboux");
        consumer.onSurveyCompleted(survey("s-9", "T7 Les Hiboux", 0, 0.0));
        assertEquals(0, teamTotal(8808L));
        assertEquals(0, teamBonusRepository.count());
    }

    @Test
    void bonusCountsInTheTeamLeaderboard() {
        team(8809L, "T7 Alpha");
        team(8810L, "T7 Beta");
        service.addPoints(new AddPointsRequest(8002L, 30, "TEST", null, 8809L));
        consumer.onSurveyCompleted(survey("s-10", "T7 Beta", 5, 5.0)); // Beta : 50 points, Alpha : 30
        var leaderboard = teamService.getLeaderboard(10);
        assertEquals(8810L, leaderboard.get(0).teamId());
        assertEquals(50, leaderboard.get(0).totalPoints());
        assertEquals(8809L, leaderboard.get(1).teamId());
        assertEquals(30, leaderboard.get(1).totalPoints());
    }

    @Test
    void messageWithUnknownTypeIdHeaderIsReadAsTheListenerParameterType() {
        // MS6 envoie un en-tete __TypeId__ qui designe une classe absente de MS5 : il doit etre ignore.
        String json = "{\"eventId\":\"s-11\",\"surveyId\":7,\"groupName\":\"Equipe 3\","
                + "\"responseCount\":4,\"averageScore\":4.25}";
        MessageProperties properties = new MessageProperties();
        properties.setContentType("application/json");
        properties.setHeader("__TypeId__", "com.awd.feedback.event.SurveyCompletedEvent");
        properties.setInferredArgumentType(SurveyCompletedEvent.class);
        Object converted = new RabbitMQConfig().jsonMessageConverter()
                .fromMessage(new Message(json.getBytes(StandardCharsets.UTF_8), properties));
        assertEquals(new SurveyCompletedEvent("s-11", 7L, "Equipe 3", 4L, 4.25), converted);
    }
}
