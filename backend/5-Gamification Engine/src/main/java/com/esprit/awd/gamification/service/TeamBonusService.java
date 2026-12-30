package com.esprit.awd.gamification.service;

import com.esprit.awd.gamification.event.SurveyCompletedEvent;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.Team;
import com.esprit.awd.gamification.model.TeamBonus;
import com.esprit.awd.gamification.repository.TeamBonusRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Attribue des points a une equipe quand un sondage de MS6 est cloture.
 * Points = moyenne des scores (1 a 5) x gamification.survey-points-per-score (10 par defaut), soit 10 a 50 points.
 * L'equipe est retrouvee avec groupName : par son nom, ou par son numero ("Equipe 3", "Groupe 3", "Team 3").
 */
@Service
public class TeamBonusService {

    static final Pattern GROUP_NUMBER = Pattern.compile("(?i)^(?:equipe|groupe|group|team)\\s*(\\d+)$");

    private final TeamRepository teamRepository;
    private final TeamBonusRepository teamBonusRepository;
    private final int pointsPerScore;

    public TeamBonusService(TeamRepository teamRepository,
                            TeamBonusRepository teamBonusRepository,
                            @Value("${gamification.survey-points-per-score:10}") int pointsPerScore) {
        this.teamRepository = teamRepository;
        this.teamBonusRepository = teamBonusRepository;
        this.pointsPerScore = pointsPerScore;
    }

    /**
     * @return les points attribues, ou 0 si rien n'a ete attribue (evenement deja traite, aucune reponse)
     * @throws InvalidRequestException message incomplet ou invalide
     * @throws NoSuchElementException  aucune equipe ne correspond a groupName
     */
    @Transactional
    public int awardSurveyBonus(SurveyCompletedEvent event) {
        validate(event);

        if (teamBonusRepository.existsByEventId(event.eventId())) {
            return 0; // evenement deja traite
        }
        if (event.responseCount() == 0) {
            return 0; // sondage sans reponse : rien a recompenser
        }
        Team team = findTeam(event.groupName().trim());
        int points = (int) Math.round(event.averageScore() * pointsPerScore);
        if (points <= 0) {
            return 0;
        }
        teamBonusRepository.save(new TeamBonus(team.getId(), points,
                "SURVEY_COMPLETED:" + event.surveyId(), event.eventId()));
        return points;
    }

    private void validate(SurveyCompletedEvent event) {
        if (event == null) {
            throw new InvalidRequestException("feedback.survey.completed vide");
        }
        if (event.eventId() == null || event.eventId().isBlank()) {
            throw new InvalidRequestException("feedback.survey.completed incomplet : eventId obligatoire");
        }
        if (event.surveyId() == null) {
            throw new InvalidRequestException("feedback.survey.completed incomplet : surveyId obligatoire");
        }
        if (event.groupName() == null || event.groupName().isBlank()) {
            throw new InvalidRequestException("feedback.survey.completed incomplet : groupName obligatoire");
        }
        if (event.responseCount() == null || event.responseCount() < 0) {
            throw new InvalidRequestException("feedback.survey.completed invalide : responseCount >= 0 obligatoire");
        }
        Double score = event.averageScore();
        if (score == null || score.isNaN() || score < 0 || score > 5) {
            throw new InvalidRequestException("feedback.survey.completed invalide : averageScore doit etre entre 0 et 5");
        }
    }

    private Team findTeam(String groupName) {
        Optional<Team> byName = teamRepository.findFirstByNameIgnoreCaseOrderByIdAsc(groupName);
        if (byName.isPresent()) {
            return byName.get();
        }
        Matcher m = GROUP_NUMBER.matcher(groupName);
        if (m.matches()) {
            try {
                Optional<Team> byId = teamRepository.findById(Long.parseLong(m.group(1)));
                if (byId.isPresent()) {
                    return byId.get();
                }
            } catch (NumberFormatException ignored) {
                // numero trop grand : aucune equipe ne peut correspondre
            }
        }
        throw new NoSuchElementException("Aucune equipe ne correspond au groupe \"" + groupName + "\"");
    }
}
